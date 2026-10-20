package cn.cnpcstealth.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Gate CNPC targeting and expose the stealth script handle on its native AI object. */
public final class TargetTransformer implements IClassTransformer {
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null) return null;
        if ("noppes.npcs.entity.data.DataAI".equals(transformedName)) return addStealthAccess(bytes);
        if ("noppes.npcs.api.wrapper.NPCWrapper".equals(transformedName)
            || "noppes.npcs.api.entity.ICustomNpc".equals(transformedName)) return addFakeAliveAccess(bytes);
        if (!"noppes.npcs.entity.EntityNPCInterface".equals(transformedName)) return bytes;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!(method.name.equals("setAttackTarget") || method.name.equals("func_70624_b") || method.name.equals("onAttack"))
                || !method.desc.endsWith(")V") || Type.getArgumentTypes(method.desc).length != 1) continue;
            InsnList gate = new InsnList();
            LabelNode allowed = new LabelNode();
            gate.add(new VarInsnNode(Opcodes.ALOAD, 0));
            gate.add(new VarInsnNode(Opcodes.ALOAD, 1));
            gate.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "cn/cnpcstealth/ai/StealthController",
                "allowTarget", "(Ljava/lang/Object;Ljava/lang/Object;)Z", false));
            gate.add(new JumpInsnNode(Opcodes.IFNE, allowed));
            gate.add(new InsnNode(Opcodes.RETURN));
            gate.add(allowed);
            // The new branch lands with the original entry locals and an empty stack.
            gate.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            method.instructions.insert(gate);
            patched = true;
        }
        if (!patched) throw new IllegalStateException("CNPC Stealth: unsupported CNPC setAttackTarget signature");
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private byte[] addStealthAccess(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean hasNpc = false;
        for (FieldNode field : node.fields) {
            if (field.name.equals("npc") && field.desc.equals("Lnoppes/npcs/entity/EntityNPCInterface;")
                && (field.access & Opcodes.ACC_STATIC) == 0) hasNpc = true;
        }
        if (!hasNpc) throw new IllegalStateException("CNPC Stealth: unsupported DataAI NPC field");
        for (MethodNode method : node.methods) {
            if (method.name.equals("getStealth") && Type.getArgumentTypes(method.desc).length == 0) {
                if (method.desc.equals("()Lcn/cnpcstealth/api/NpcStealth;")
                    && (method.access & Opcodes.ACC_PUBLIC) != 0 && (method.access & Opcodes.ACC_STATIC) == 0)
                    return bytes;
                throw new IllegalStateException("CNPC Stealth: conflicting DataAI.getStealth method");
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "getStealth",
            "()Lcn/cnpcstealth/api/NpcStealth;", null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, "npc",
            "Lnoppes/npcs/entity/EntityNPCInterface;"));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "cn/cnpcstealth/api/StealthAPI",
            "get", "(Ljava/lang/Object;)Lcn/cnpcstealth/api/NpcStealth;", false));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private byte[] addFakeAliveAccess(byte[] bytes) {
        ClassNode node = new ClassNode(); new ClassReader(bytes).accept(node, 0);
        boolean isInterface = (node.access & Opcodes.ACC_INTERFACE) != 0, changed = false;
        for (String name : new String[]{"isFakeAlive", "setFakeAlive"}) {
            String descriptor = name.equals("isFakeAlive") ? "()Z" : "(Z)V";
            MethodNode existing = null;
            for (MethodNode method : node.methods) if (method.name.equals(name)) existing = method;
            if (existing != null) {
                if (!existing.desc.equals(descriptor) || (existing.access & Opcodes.ACC_PUBLIC) == 0
                    || (existing.access & Opcodes.ACC_STATIC) != 0)
                    throw new IllegalStateException("CNPC Stealth: conflicting NPC." + name + " method");
                continue;
            }
            MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC | (isInterface ? Opcodes.ACC_ABSTRACT : 0),
                name, descriptor, null, null);
            if (!isInterface) {
                method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                if (name.equals("setFakeAlive")) method.instructions.add(new VarInsnNode(Opcodes.ILOAD, 1));
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "cn/cnpcstealth/api/FakeAlive", name,
                    name.equals("isFakeAlive") ? "(Ljava/lang/Object;)Z" : "(Ljava/lang/Object;Z)V", false));
                method.instructions.add(new InsnNode(name.equals("isFakeAlive") ? Opcodes.IRETURN : Opcodes.RETURN));
            }
            node.methods.add(method); changed = true;
        }
        if (!changed) return bytes;
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS); node.accept(writer); return writer.toByteArray();
    }
}
