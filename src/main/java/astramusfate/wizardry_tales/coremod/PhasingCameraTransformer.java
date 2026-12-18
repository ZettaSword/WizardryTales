package astramusfate.wizardry_tales.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** Stops third-person camera collision checks from changing camera distance while phased. */
public final class PhasingCameraTransformer implements IClassTransformer {
    private static final String RENDERER_CLASS = "net.minecraft.client.renderer.EntityRenderer";
    private static final String HANDLER = "astramusfate/wizardry_tales/client/PhasingViewHandler";
    private static final String SIZE_CAMERA_HANDLER = "astramusfate/wizardry_tales/client/ChantSizeCameraHandler";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        String className = transformedName == null ? name : transformedName;
        if (!RENDERER_CLASS.equals(className) || basicClass == null) return basicClass;

        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] changedCallSites = {0};
        int[] adjustedEyeHeights = {0};
        StringBuilder floatVoidMethods = new StringBuilder();
        StringBuilder rayTraceCandidates = new StringBuilder();
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                if ("(F)V".equals(descriptor)) {
                    if (floatVoidMethods.length() > 0) floatVoidMethods.append(',');
                    floatVoidMethods.append(methodName);
                }
                // In the reobfuscated 1.12.2 client orientCamera is named f(F)V.
                if (!("orientCamera".equals(methodName) || "func_78467_g".equals(methodName)
                        || "f".equals(methodName))
                        || !"(F)V".equals(descriptor)) return method;

                return new MethodVisitor(Opcodes.ASM5, method) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String calledName,
                                                String calledDescriptor, boolean isInterface) {
                        super.visitMethodInsn(opcode, owner, calledName, calledDescriptor, isInterface);
                        if (isRayTraceCandidate(calledName, calledDescriptor)) {
                            if (rayTraceCandidates.length() > 0) rayTraceCandidates.append(" | ");
                            rayTraceCandidates.append(owner).append('.').append(calledName)
                                    .append(calledDescriptor);
                        }
                        if (isCameraRayTrace(calledName, calledDescriptor)) {
                            // Keep the ray trace result on the stack and let a client helper
                            // discard it only while phasing. This avoids injecting branch frames
                            // into Minecraft's obfuscated camera method.
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, HANDLER, "filterCameraCollision",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                            super.visitTypeInsn(Opcodes.CHECKCAST,
                                    Type.getReturnType(calledDescriptor).getInternalName());
                            changedCallSites[0]++;
                        }
                        if (isCameraEyeHeight(calledName, calledDescriptor)) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, SIZE_CAMERA_HANDLER,
                                    "adjustThirdPersonEyeHeight", "(F)F", false);
                            adjustedEyeHeights[0]++;
                        }
                    }
                };
            }
        };
        reader.accept(visitor, 0);
        if (changedCallSites[0] > 0 || adjustedEyeHeights[0] > 0) {
            System.out.println("[WizardryTales] Phasing camera collision bypass installed: "
                    + changedCallSites[0] + " third-person camera ray trace(s); adjusted "
                    + adjustedEyeHeights[0] + " camera eye-height call(s) for small players.");
            return writer.toByteArray();
        }
        System.out.println("[WizardryTales] Phasing camera collision bypass did not match EntityRenderer; "
                + "third-person camera may still collide with blocks. (F)V methods=" + floatVoidMethods
                + "; camera ray-trace candidates=" + rayTraceCandidates + ".");
        return basicClass;
    }

    private static boolean isCameraRayTrace(String methodName, String descriptor) {
        Type returnType = Type.getReturnType(descriptor);
        if (!("rayTraceBlocks".equals(methodName) || "func_72933_a".equals(methodName)
                || "func_147447_a".equals(methodName) || "a".equals(methodName))
                || returnType.getSort() != Type.OBJECT) return false;
        Type[] arguments = Type.getArgumentTypes(descriptor);
        // orientCamera uses the two-vector overload. The five-argument overload is also
        // covered for Forge variants. Owner and class names may be obfuscated at this stage.
        boolean vectorPair = arguments.length == 2
                && arguments[0].getSort() == Type.OBJECT
                && arguments[1].getSort() == Type.OBJECT;
        boolean explicitFlags = arguments.length == 5
                && arguments[0].getSort() == Type.OBJECT
                && arguments[1].getSort() == Type.OBJECT
                && arguments[2].getSort() == Type.BOOLEAN
                && arguments[3].getSort() == Type.BOOLEAN
                && arguments[4].getSort() == Type.BOOLEAN;
        return vectorPair || explicitFlags;
    }

    private static boolean isCameraEyeHeight(String methodName, String descriptor) {
        return "()F".equals(descriptor) && ("getEyeHeight".equals(methodName)
                || "func_70047_e".equals(methodName) || "e".equals(methodName));
    }

    private static boolean isRayTraceCandidate(String methodName, String descriptor) {
        if ("rayTraceBlocks".equals(methodName) || "func_72933_a".equals(methodName)
                || "func_147447_a".equals(methodName) || "a".equals(methodName)) return true;
        Type[] arguments = Type.getArgumentTypes(descriptor);
        return arguments.length == 2 || arguments.length == 5;
    }
}
