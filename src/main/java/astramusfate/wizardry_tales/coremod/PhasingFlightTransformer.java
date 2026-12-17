package astramusfate.wizardry_tales.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Keeps vanilla EntityPlayerSP from disabling flight while Phasing is active. */
public final class PhasingFlightTransformer implements IClassTransformer {
    private static final String PLAYER_CLASS = "net.minecraft.client.entity.EntityPlayerSP";
    private static final String HANDLER = "astramusfate/wizardry_tales/client/PhasingViewHandler";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        String className = transformedName == null ? name : transformedName;
        if (!PLAYER_CLASS.equals(className) || basicClass == null) return basicClass;

        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        boolean[] changed = {false};
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                if (!("onLivingUpdate".equals(methodName) || "func_70636_d".equals(methodName))
                        || !"()V".equals(descriptor)) return method;

                return new MethodVisitor(Opcodes.ASM5, method) {
                    @Override
                    public void visitFieldInsn(int opcode, String owner, String fieldName, String fieldDescriptor) {
                        super.visitFieldInsn(opcode, owner, fieldName, fieldDescriptor);
                        if (opcode == Opcodes.PUTFIELD
                                && owner.endsWith("PlayerCapabilities")
                                && ("isFlying".equals(fieldName) || "field_75100_b".equals(fieldName))
                                && "Z".equals(fieldDescriptor)) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, HANDLER,
                                    "maintainPhasingFlight", "()V", false);
                            changed[0] = true;
                        }
                    }
                };
            }
        };
        reader.accept(visitor, 0);
        return changed[0] ? writer.toByteArray() : basicClass;
    }
}
