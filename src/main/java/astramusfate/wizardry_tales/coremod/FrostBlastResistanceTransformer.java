package astramusfate.wizardry_tales.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Wraps both Forge explosion-resistance calls so frost can vary by block position. */
public final class FrostBlastResistanceTransformer implements IClassTransformer {
    private static final String TARGET_CLASS = "net.minecraft.world.Explosion";
    private static final String HOOK = "astramusfate/wizardry_tales/chanting/FrostBlastResistance";
    private static final String OBJECT_HOOK_DESC =
            "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)F";
    private static final String ENTITY_RESISTANCE_MAPPED =
            "(Lnet/minecraft/world/Explosion;Lnet/minecraft/world/World;"
                    + "Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/state/IBlockState;)F";
    private static final String ENTITY_RESISTANCE_OBF = "(Lamp;Lamu;Let;Lawt;)F";
    private static final String BLOCK_RESISTANCE_MAPPED =
            "(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;"
                    + "Lnet/minecraft/entity/Entity;Lnet/minecraft/world/Explosion;)F";
    private static final String BLOCK_RESISTANCE_OBF = "(Lamu;Let;Lvg;Lamp;)F";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        String className = transformedName == null ? name : transformedName;
        if (!TARGET_CLASS.equals(className) || basicClass == null) return basicClass;

        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] replacements = {0, 0};
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM5, method) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String calledName,
                                                String calledDescriptor, boolean isInterface) {
                        if (opcode == Opcodes.INVOKEVIRTUAL && isEntity(owner, calledDescriptor)) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK, "entityResistance",
                                    OBJECT_HOOK_DESC, false);
                            replacements[0]++;
                            return;
                        }
                        if (opcode == Opcodes.INVOKEVIRTUAL && isBlock(owner, calledDescriptor)) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK, "blockResistance",
                                    OBJECT_HOOK_DESC, false);
                            replacements[1]++;
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, calledName, calledDescriptor, isInterface);
                    }
                };
            }
        };

        reader.accept(visitor, 0);
        if (replacements[0] + replacements[1] > 0) {
            System.out.println("[WizardryTales] Installed frost-aware explosion resistance (Entity="
                    + replacements[0] + ", Block=" + replacements[1] + ").");
            return writer.toByteArray();
        }
        System.out.println("[WizardryTales] Could not find Forge explosion resistance call sites.");
        return basicClass;
    }

    private static boolean isEntity(String owner, String descriptor) {
        return ("net/minecraft/entity/Entity".equals(owner) || "vg".equals(owner))
                && (ENTITY_RESISTANCE_MAPPED.equals(descriptor) || ENTITY_RESISTANCE_OBF.equals(descriptor));
    }

    private static boolean isBlock(String owner, String descriptor) {
        return ("net/minecraft/block/Block".equals(owner) || "aow".equals(owner))
                && (BLOCK_RESISTANCE_MAPPED.equals(descriptor) || BLOCK_RESISTANCE_OBF.equals(descriptor));
    }
}
