package ru.phonechat;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

public class PhoneChatClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Убираем ванильный чат с игрового экрана
		HudElementRegistry.replaceElement(VanillaHudElements.CHAT, original -> (graphics, delta) -> {
		});
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("phonechat", "toasts"), Notifications::render);

		// Перехватываем клавишу чата раньше игры (команды через "/" открываются как обычно)
		ClientTickEvents.START_CLIENT_TICK.register(client -> {
			if (client.player == null || client.screen != null) return;
			boolean open = false;
			while (client.options.keyChat.consumeClick()) open = true;
			if (open) client.setScreen(new PhoneChatScreen());
		});

		// Сообщения игроков
		ClientReceiveMessageEvents.CHAT.register((message, signed, sender, type, time) -> {
			if (sender == null) {
				ChatStore.add("", message.getString(), ChatStore.Kind.SYSTEM);
				return;
			}
			var player = Minecraft.getInstance().player;
			boolean own = player != null && player.getUUID().equals(sender.id());
			// Обычный чат показываем без "<ник>", а /msg, /me и т.п. целиком
			boolean plain = signed != null && signed.filterMask().isEmpty() && type.chatType().is(ChatType.CHAT);
			String text = plain ? signed.decoratedContent().getString() : message.getString();
			ChatStore.add(sender.name(), text, own ? ChatStore.Kind.OWN : ChatStore.Kind.PLAYER);
		});

		// Системные сообщения, вход и выход
		ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
			if (overlay) return message; // надписи над хотбаром не трогаем

			if (message.getContents() instanceof TranslatableContents content && content.getArgs().length > 0) {
				String key = content.getKey();
				boolean join = key.startsWith("multiplayer.player.joined");
				boolean leave = key.equals("multiplayer.player.left");
				if (join || leave) {
					Object arg = content.getArgs()[0];
					String name = arg instanceof Component c ? c.getString() : String.valueOf(arg);
					String text = name + (join ? " - подключение к сети" : " - ошибка подключения к сети");
					ChatStore.add("", text, join ? ChatStore.Kind.JOIN : ChatStore.Kind.LEAVE);
					return Component.literal(text);
				}
			}

			ChatStore.add("", message.getString(), ChatStore.Kind.SYSTEM);
			return message;
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ChatStore.clear());
	}
}
