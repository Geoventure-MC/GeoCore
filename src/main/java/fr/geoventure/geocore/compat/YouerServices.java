package fr.geoventure.geocore.compat;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * SuperMartijn642's Core Lib (needed by Rechiseled) captures the {@code Services} that {@code Main.main} creates, at the
 * vanilla call {@code Services.create(discovery, File)}. Youer calls a four-argument {@code create}, so that mixin finds
 * nothing and stops the server. On Youer only, a never-taken branch holding the vanilla call is added after the real
 * one for the mixin to find, and {@link #captured} gives Core Lib the real object.
 */
public final class YouerServices {
    private static final String SERVICES = "net/minecraft/server/Services";
    private static final String VANILLA =
            "(Lcom/mojang/authlib/services/MinecraftServicesDiscoveryService;Ljava/io/File;)L" + SERVICES + ";";

    private YouerServices() {
    }

    static void addVanillaCall(ClassNode main) {
        for (var method : main.methods) {
            if (!method.name.equals("main")) continue;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode call) || !call.owner.equals(SERVICES) || !call.name.equals("create")
                        || call.desc.equals(VANILLA)) continue;
                AbstractInsnNode next = call.getNext();
                while (next != null && next.getOpcode() < 0) next = next.getNext();
                if (!(next instanceof VarInsnNode store) || store.getOpcode() != Opcodes.ASTORE) continue;
                LabelNode skip = new LabelNode();
                InsnList added = new InsnList();
                added.add(new VarInsnNode(Opcodes.ALOAD, store.var));
                added.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "fr/geoventure/geocore/compat/YouerServices",
                        "captured", "(Ljava/lang/Object;)V", false));
                added.add(new InsnNode(Opcodes.ICONST_0));
                added.add(new JumpInsnNode(Opcodes.IFEQ, skip));
                added.add(new InsnNode(Opcodes.ACONST_NULL));
                added.add(new InsnNode(Opcodes.ACONST_NULL));
                added.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SERVICES, "create", VANILLA, false));
                added.add(new VarInsnNode(Opcodes.ASTORE, store.var));
                added.add(skip);
                method.instructions.insert(store, added);
                method.maxStack = Math.max(method.maxStack, 2);
                return;
            }
        }
    }

    /** Called from Youer's {@code Main.main} with the server's Services. */
    public static void captured(Object services) {
        try {
            var field = Class.forName("com.supermartijn642.core.CoreLib").getDeclaredField("services");
            field.setAccessible(true);
            field.set(null, services);
        } catch (ClassNotFoundException absent) {
            // Core Lib is not installed
        } catch (ReflectiveOperationException e) {
            System.err.println("[GeoCore] Services non transmis a Core Lib : " + e);
        }
    }
}
