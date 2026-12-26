package ru.phonechat;

import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Всплывающие уведомления в правом верхнем углу, пока телефон закрыт. */
final class Notifications {
	private static final int WIDTH = 150;

	static void render(GuiGraphics g, DeltaTracker delta) {
		ChatStore.expireToasts();
		if (PhoneChatScreen.isOpen()) return;

		Font font = Minecraft.getInstance().font;
		int x = g.guiWidth() - WIDTH - 4;
		int y = 4;

		for (ChatStore.Message m : ChatStore.TOASTS) {
			List<FormattedCharSequence> lines = font.split(Component.literal(m.text()), WIDTH - 12);
			int count = Math.min(lines.size(), 3);
			int height = 18 + count * 10;
			boolean accent = m.kind() == ChatStore.Kind.LEAVE;

			g.fill(x, y, x + WIDTH, y + height, Theme.WHITE);
			g.fill(x, y, x + 3, y + height, accent ? Theme.ORANGE : Theme.BLUE);
			String title = m.sender().isEmpty() ? "Сеть" : m.sender();
			g.drawString(font, title, x + 8, y + 4, accent ? Theme.ORANGE : Theme.BLUE, false);
			g.drawString(font, m.time(), x + WIDTH - 4 - font.width(m.time()), y + 4, Theme.BLUE, false);
			for (int i = 0; i < count; i++) {
				g.drawString(font, lines.get(i), x + 8, y + 15 + i * 10, Theme.NAVY, false);
			}
			y += height + 3;
		}
	}
}
