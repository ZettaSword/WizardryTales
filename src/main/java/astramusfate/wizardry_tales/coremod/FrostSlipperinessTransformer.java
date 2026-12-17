package astramusfate.wizardry_tales.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** Routes living-entity ground friction through the position-aware frost lookup. */
public final class FrostSlipperinessTransformer implements IClassTransformer {
    private static final String TARGET_CLASS = "net.minecraft.entity.EntityLivingBase";
    private static final String SLIP_HOOK = "astramusfate/wizardry_tales/events/FrostCoatingSlipperiness";
    private static final String SLIP_HOOK_DESC =
            "(Lnet/minecraft/block/Block;Lnet/minecraft/block/state/IBlockState;"
                    + "Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/math/BlockPos;"
                    + "Lnet/minecraft/entity/Entity;)F";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        String className = transformedName == null ? name : transformedName;
        if (!TARGET_CLASS.equals(className) || basicClass == null) return basicClass;

        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] replacements = {0};
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                // The travel method has this stable descriptor in both mapped and obfuscated runtimes.
                if (!"(FFF)V".equals(descriptor)) return method;
                return new MethodVisitor(Opcodes.ASM5, method) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String calledName,
                                                String calledDescriptor, boolean isInterface) {
                        if (opcode == Opcodes.INVOKEVIRTUAL && isSlipperinessDescriptor(calledDescriptor)) {
                            // Keep the receiver on the stack as the first explicit static argument.
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, SLIP_HOOK, "getSlipperiness",
                                    SLIP_HOOK_DESC, false);
                            replacements[0]++;
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, calledName, calledDescriptor, isInterface);
                    }
                };
            }
        };

        reader.accept(visitor, 0);
        if (replacements[0] > 0) {
            System.out.println("[WizardryTales] Installed frost-aware ground friction in EntityLivingBase.travel ("
                    + replacements[0] + " call sites).");
            return writer.toByteArray();
        }
        System.out.println("[WizardryTales] Could not find ground slipperiness call sites in EntityLivingBase.travel.");
        return basicClass;
    }

    private static boolean isSlipperinessDescriptor(String descriptor) {
        Type[] arguments = Type.getArgumentTypes(descriptor);
        if (!Type.FLOAT_TYPE.equals(Type.getReturnType(descriptor)) || arguments.length != 4) return false;
        for (Type argument : arguments) {
            if (argument.getSort() != Type.OBJECT) return false;
        }
        return true;
    }
}
