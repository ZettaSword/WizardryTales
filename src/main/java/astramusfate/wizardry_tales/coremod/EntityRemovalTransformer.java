package astramusfate.wizardry_tales.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Adds a fallback death-record hook when mods remove living entities without Forge death events. */
public final class EntityRemovalTransformer implements IClassTransformer {
    private static final String ENTITY_CLASS = "net.minecraft.entity.Entity";
    private static final String WORLD_CLASS = "net.minecraft.world.World";
    private static final String REMOVE_ENTITY_DESCRIPTOR = "(Lnet/minecraft/entity/Entity;)V";
    private static final String OBF_REMOVE_ENTITY_DESCRIPTOR = "(Lvg;)V";
    private static final String RESTORE_MANAGER = "astramusfate/wizardry_tales/events/ResurrectionManager";
    private static final String ENTITY_HOOK_DESCRIPTOR = "(Ljava/lang/Object;)V";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        String className = transformedName == null ? name : transformedName;
        if (basicClass == null || !ENTITY_CLASS.equals(className) && !WORLD_CLASS.equals(className)) {
            return basicClass;
        }

        boolean entityClass = ENTITY_CLASS.equals(className);
        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        boolean[] changed = {false};
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                if (!(entityClass ? isSetDeadMethod(methodName, descriptor)
                        : isWorldRemoveEntityMethod(methodName, descriptor))) return method;

                return new MethodVisitor(Opcodes.ASM5, method) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        // Entity.setDead uses this; World.removeEntity takes the entity as argument 1.
                        super.visitVarInsn(Opcodes.ALOAD, entityClass ? 0 : 1);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, RESTORE_MANAGER,
                                "recordModdedRemoval", ENTITY_HOOK_DESCRIPTOR, false);
                        changed[0] = true;
                    }
                };
            }
        };

        reader.accept(visitor, 0);
        if (changed[0]) {
            System.out.println(entityClass
                    ? "[WizardryTales] Installed modded removal capture in Entity.setDead."
                    : "[WizardryTales] Installed modded removal capture in World.removeEntity.");
        } else {
            System.out.println(entityClass
                    ? "[WizardryTales] Could not find Entity.setDead to install mob death capture."
                    : "[WizardryTales] Could not find World.removeEntity to install mob death capture.");
        }
        return changed[0] ? writer.toByteArray() : basicClass;
    }

    private static boolean isSetDeadMethod(String methodName, String descriptor) {
        return "()V".equals(descriptor)
                && ("setDead".equals(methodName) || "func_70106_y".equals(methodName)
                || "X".equals(methodName));
    }

    private static boolean isWorldRemoveEntityMethod(String methodName, String descriptor) {
        if (!("removeEntity".equals(methodName) || "func_72900_e".equals(methodName)
                || "e".equals(methodName))) return false;
        return REMOVE_ENTITY_DESCRIPTOR.equals(descriptor) || OBF_REMOVE_ENTITY_DESCRIPTOR.equals(descriptor);
    }
}
