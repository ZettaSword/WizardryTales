package astramusfate.wizardry_tales.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** Adds the cosmetic pose after vanilla arm angles are computed; only the client ModelBiped is targeted. */
public final class VoiceChantModelTransformer implements IClassTransformer {
    private static final String TARGET = "net.minecraft.client.model.ModelBiped";
    private static final String HOOK = "astramusfate/wizardry_tales/client/VoiceChantModelHooks";
    private static final String METHOD = "(Ljava/lang/Object;Ljava/lang/Object;)V";

    @Override public byte[] transform(String name, String transformedName, byte[] basicClass) {
        String className = transformedName == null ? name : transformedName;
        if (!TARGET.equals(className) || basicClass == null) return basicClass;
        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        final boolean[] changed = {false};
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                                       String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                if (!("setRotationAngles".equals(methodName) || "func_78087_a".equals(methodName)
                        || "a".equals(methodName)) || !isPlayerModelAngles(descriptor)) return method;
                return new MethodVisitor(Opcodes.ASM5, method) {
                    @Override public void visitInsn(int opcode) {
                        if (opcode == Opcodes.RETURN) {
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitVarInsn(Opcodes.ALOAD, 7);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK, "applyPose", METHOD, false);
                            changed[0] = true;
                        }
                        super.visitInsn(opcode);
                    }
                };
            }
        };
        reader.accept(visitor, 0);
        if (changed[0]) {
            System.out.println("[Wizardry Tales] Installed voice-chant player arm pose hook.");
            return writer.toByteArray();
        }
        System.out.println("[Wizardry Tales] Could not find ModelBiped.setRotationAngles for voice-chant pose.");
        return basicClass;
    }

    private static boolean isPlayerModelAngles(String descriptor) {
        Type[] arguments = Type.getArgumentTypes(descriptor);
        if (arguments.length != 7 || Type.VOID_TYPE != Type.getReturnType(descriptor)) return false;
        for (int i = 0; i < 6; i++) if (!Type.FLOAT_TYPE.equals(arguments[i])) return false;
        return arguments[6].getSort() == Type.OBJECT;
    }
}
