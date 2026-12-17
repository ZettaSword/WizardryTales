package astramusfate.wizardry_tales.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** Records source water and lava placed directly by vanilla buckets. */
public final class FluidBucketTransformer implements IClassTransformer {
    private static final String TARGET_CLASS = "net.minecraft.item.ItemBucket";
    private static final String PLACE_METHOD_DESCRIPTOR =
            "(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;)Z";
    private static final String RESTORE_MANAGER = "astramusfate/wizardry_tales/events/ExplosionRepairManager";
    private static final String HOOK_DESCRIPTOR = "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        String className = transformedName == null ? name : transformedName;
        if (!TARGET_CLASS.equals(className) || basicClass == null) return basicClass;

        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        boolean[] changed = {false};
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                if (!isBucketPlacementMethod(access, methodName, descriptor)) return method;

                return new MethodVisitor(Opcodes.ASM5, method) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        // Instance method locals: bucket, player, world, destination position.
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitVarInsn(Opcodes.ALOAD, 2);
                        super.visitVarInsn(Opcodes.ALOAD, 3);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, RESTORE_MANAGER,
                                "recordBucketLiquidPlacement", HOOK_DESCRIPTOR, false);
                        changed[0] = true;
                    }
                };
            }
        };

        reader.accept(visitor, 0);
        if (changed[0]) {
            System.out.println("[WizardryTales] Installed liquid placement capture in ItemBucket.tryPlaceContainedLiquid.");
        } else if (TARGET_CLASS.equals(className)) {
            System.out.println("[WizardryTales] Could not find ItemBucket.tryPlaceContainedLiquid to install liquid placement capture.");
        }
        return changed[0] ? writer.toByteArray() : basicClass;
    }

    private static boolean isBucketPlacementMethod(int access, String methodName, String descriptor) {
        if ((access & Opcodes.ACC_STATIC) != 0) return false;
        if (PLACE_METHOD_DESCRIPTOR.equals(descriptor)
                || "tryPlaceContainedLiquid".equals(methodName)
                || "func_180616_a".equals(methodName)) return true;

        // The production method name and Minecraft argument types are obfuscated.
        Type[] arguments = Type.getArgumentTypes(descriptor);
        if (arguments.length != 3 || Type.getReturnType(descriptor).getSort() != Type.BOOLEAN) return false;
        for (Type argument : arguments) {
            if (argument.getSort() != Type.OBJECT) return false;
        }
        return true;
    }
}
