package astramusfate.wizardry_tales.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** Enables RenderGlobal's vanilla spectator traversal only for the local Phasing visual. */
public final class PhasingSpectatorTerrainTransformer implements IClassTransformer {
    private static final String RENDER_GLOBAL = "net.minecraft.client.renderer.RenderGlobal";
    private static final String HANDLER = "astramusfate/wizardry_tales/client/PhasingViewHandler";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        String className = transformedName == null ? name : transformedName;
        if (!RENDER_GLOBAL.equals(className) || basicClass == null) return basicClass;

        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] changed = {0};
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                int spectatorLocal = getSpectatorArgumentLocal(methodName, descriptor);
                if (spectatorLocal < 0) return method;

                return new MethodVisitor(Opcodes.ASM5, method) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        // This argument is consumed only by setupTerrain's chunk visibility
                        // traversal. Vanilla uses it to bypass opaque-camera-chunk occlusion.
                        // OR preserves real spectator mode and changes nothing after Phasing ends.
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, HANDLER,
                                "isPhasing", "()Z", false);
                        super.visitVarInsn(Opcodes.ILOAD, spectatorLocal);
                        super.visitInsn(Opcodes.IOR);
                        super.visitVarInsn(Opcodes.ISTORE, spectatorLocal);
                        changed[0]++;
                    }
                };
            }
        };

        reader.accept(visitor, 0);
        if (changed[0] > 0) {
            System.out.println("[WizardryTales] Phasing enabled vanilla spectator terrain traversal in "
                    + "RenderGlobal.setupTerrain (" + changed[0] + " method match(es)).");
            return writer.toByteArray();
        }

        System.out.println("[WizardryTales] Phasing spectator terrain hook did not match RenderGlobal.setupTerrain.");
        return basicClass;
    }

    private static int getSpectatorArgumentLocal(String methodName, String descriptor) {
        if (!("setupTerrain".equals(methodName) || "func_174970_a".equals(methodName)
                || "a".equals(methodName)) || !Type.VOID_TYPE.equals(Type.getReturnType(descriptor))) {
            return -1;
        }

        Type[] arguments = Type.getArgumentTypes(descriptor);
        if (arguments.length != 5
                || arguments[0].getSort() != Type.OBJECT
                || !Type.DOUBLE_TYPE.equals(arguments[1])
                || arguments[2].getSort() != Type.OBJECT
                || !Type.INT_TYPE.equals(arguments[3])
                || !Type.BOOLEAN_TYPE.equals(arguments[4])) {
            return -1;
        }

        int local = 1; // RenderGlobal instance occupies local 0.
        for (int i = 0; i < arguments.length - 1; i++) {
            local += arguments[i].getSize();
        }
        return local;
    }
}
