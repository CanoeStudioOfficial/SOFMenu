package com.canoestudios.sofmenu.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Minecraft 1.12.2 directly constructs LoadingScreenRenderer in both its
 * startup and resize paths. Replacing those constructor calls is necessary:
 * a normal Forge event cannot run between the assignment and the next loading
 * progress update when the window is resized during world loading.
 */
public final class LoadingRendererTransformer implements IClassTransformer {

    private static final String MINECRAFT_DEOBF = "net.minecraft.client.Minecraft";
    private static final String MINECRAFT_OBF = "bib";
    private static final String LOADING_RENDERER_DEOBF = "net/minecraft/client/LoadingScreenRenderer";
    private static final String LOADING_RENDERER_OBF = "bie";
    private static final String CUSTOM_RENDERER =
            "com/canoestudios/sofmenu/client/loading/LoadingScreenRendererCustom";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null || (!MINECRAFT_DEOBF.equals(transformedName)
                && !MINECRAFT_DEOBF.equals(name) && !MINECRAFT_OBF.equals(name))) {
            return basicClass;
        }

        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                              String signature, String[] exceptions) {
                MethodVisitor parent = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM5, parent) {
                    @Override
                    public void visitTypeInsn(int opcode, String type) {
                        if (opcode == Opcodes.NEW && isLoadingRenderer(type)) {
                            super.visitTypeInsn(opcode, CUSTOM_RENDERER);
                        } else {
                            super.visitTypeInsn(opcode, type);
                        }
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String invokedName,
                                                String invokedDescriptor, boolean isInterface) {
                        if (opcode == Opcodes.INVOKESPECIAL && "<init>".equals(invokedName)
                                && isLoadingRenderer(owner)) {
                            super.visitMethodInsn(opcode, CUSTOM_RENDERER, invokedName,
                                    invokedDescriptor, isInterface);
                        } else {
                            super.visitMethodInsn(opcode, owner, invokedName, invokedDescriptor, isInterface);
                        }
                    }
                };
            }
        };

        reader.accept(visitor, 0);
        return writer.toByteArray();
    }

    private static boolean isLoadingRenderer(String internalName) {
        return LOADING_RENDERER_DEOBF.equals(internalName) || LOADING_RENDERER_OBF.equals(internalName);
    }
}
