package astramusfate.wizardry_tales.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Keeps vanilla's invisibility state from reducing potion swirl frequency.
 */
public final class PotionParticleTransformer implements IClassTransformer {
    private static final String TARGET_CLASS = "net.minecraft.entity.EntityLivingBase";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        String className = transformedName == null ? name : transformedName;
        if (!TARGET_CLASS.equals(className) || basicClass == null) return basicClass;

        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, 0);
        boolean[] changed = {false};

        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                if (!("updatePotionEffects".equals(methodName) || "func_70679_bo".equals(methodName))
                        || !"()V".equals(descriptor)) return method;

                return new MethodVisitor(Opcodes.ASM5, method) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String calledName,
                                                String calledDescriptor, boolean isInterface) {
                        if (("isInvisible".equals(calledName) || "func_82150_aj".equals(calledName))
                                && "()Z".equals(calledDescriptor)) {
                            // Discard the entity reference and feed false to the existing branch,
                            // selecting vanilla's normal potion particle frequency. The later
                            // hide-particles check remains intact for the `off fx` chant.
                            super.visitInsn(Opcodes.POP);
                            super.visitInsn(Opcodes.ICONST_0);
                            changed[0] = true;
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, calledName, calledDescriptor, isInterface);
                    }
                };
            }
        };

        reader.accept(visitor, 0);
        return changed[0] ? writer.toByteArray() : basicClass;
    }
}
