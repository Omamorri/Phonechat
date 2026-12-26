package ru.phonechat;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Экран телефона, на котором есть только чат. */
final class PhoneChatScreen extends Screen {
	private EditBox input;
	private int left, top, phoneWidth, phoneHeight;
	private int scroll, maxScroll;

	PhoneChatScreen() {
		super(Component.literal("Связь"));
	}

	static boolean isOpen() {
		return Minecraft.getInstance().screen instanceof PhoneChatScreen;
	}

	@Override
	protected void init() {
		ChatStore.TOASTS.clear();
		phoneWidth = Math.min(190, width - 8);
		phoneHeight = Math.min(300, height - 8);
		left = (width - phoneWidth) / 2;
		top = (height - phoneHeight) / 2;

		String draft = input == null ? "" : input.getValue();
		input = new EditBox(font, left + 12, top + phoneHeight - 23, phoneWidth - 24, 12, Component.literal("Сообщение"));
		input.setMaxLength(256);
		input.setBordered(false);
		input.setTextShadow(false);
		input.setTextColor(Theme.NAVY);
		input.setHint(Component.literal("Сообщение...").withColor(Theme.BLUE));
		input.setValue(draft);
		addRenderableWidget(input);
		setInitialFocus(input);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		// Мир остаётся видимым вокруг телефона
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		int right = left + phoneWidth;
		int bottom = top + phoneHeight;

		// Корпус (со срезанными углами), экран и динамик
		g.fill(left + 3, top, right - 3, bottom, Theme.NAVY);
		g.fill(left, top + 3, right, bottom - 3, Theme.NAVY);
		g.fill(left + 5, top + 10, right - 5, bottom - 8, Theme.BACKGROUND);
		g.fill(left + phoneWidth / 2 - 18, top + 4, left + phoneWidth / 2 + 18, top + 6, Theme.BLUE);

		// Шапка
		g.fill(left + 5, top + 10, right - 5, top + 28, Theme.BLUE);
		g.drawString(font, "● Связь", left + 10, top + 15, Theme.WHITE, false);
		String clock = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
		g.drawString(font, clock, right - 10 - font.width(clock), top + 15, Theme.WHITE, false);

		// Поле ввода и домашняя полоска
		g.fill(left + 8, bottom - 28, right - 8, bottom - 12, Theme.WHITE);
		g.fill(left + 8, bottom - 12, right - 8, bottom - 11, Theme.ORANGE);
		g.fill(left + phoneWidth / 2 - 20, bottom - 5, left + phoneWidth / 2 + 20, bottom - 3, Theme.WHITE);

		drawMessages(g, top + 31, bottom - 32);
		super.render(g, mouseX, mouseY, delta);
	}

	private void drawMessages(GuiGraphics g, int areaTop, int areaBottom) {
		g.enableScissor(left + 5, areaTop, left + phoneWidth - 5, areaBottom);
		int maxText = phoneWidth - 50;
		int y = areaBottom + scroll;
		int total = 0;

		// Рисуем снизу вверх: новые сообщения внизу
		for (int i = ChatStore.HISTORY.size() - 1; i >= 0; i--) {
			ChatStore.Message m = ChatStore.HISTORY.get(i);
			boolean own = m.kind() == ChatStore.Kind.OWN;
			boolean bubble = own || m.kind() == ChatStore.Kind.PLAYER;
			List<FormattedCharSequence> lines = font.split(Component.literal(m.text()), bubble ? maxText : phoneWidth - 24);

			if (bubble) {
				String header = own ? m.time() : m.sender() + "  " + m.time();
				int w = font.width(header);
				for (FormattedCharSequence line : lines) w = Math.max(w, font.width(line));
				int h = 15 + lines.size() * 10;
				int x = own ? left + phoneWidth - 9 - w - 10 : left + 9;
				y -= h + 3;
				total += h + 3;
				g.fill(x, y, x + w + 10, y + h, own ? Theme.ORANGE : Theme.WHITE);
				g.drawString(font, header, x + 5, y + 3, own ? Theme.WHITE : Theme.BLUE, false);
				for (int l = 0; l < lines.size(); l++) {
					g.drawString(font, lines.get(l), x + 5, y + 14 + l * 10, own ? Theme.WHITE : Theme.NAVY, false);
				}
			} else {
				int color = switch (m.kind()) {
					case LEAVE -> Theme.ORANGE;
					case JOIN -> Theme.WHITE;
					default -> Theme.SKY;
				};
				int h = lines.size() * 10;
				y -= h + 4;
				total += h + 4;
				for (int l = 0; l < lines.size(); l++) {
					FormattedCharSequence line = lines.get(l);
					g.drawString(font, line, left + (phoneWidth - font.width(line)) / 2, y + l * 10, color, false);
				}
			}
		}

		g.disableScissor();
		maxScroll = Math.max(0, total - (areaBottom - areaTop));
		scroll = Math.min(scroll, maxScroll);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		scroll = Math.clamp(scroll + (int) (scrollY * 14), 0, maxScroll);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
			send();
			return true;
		}
		return super.keyPressed(event);
	}

	private void send() {
		String text = input.getValue().trim();
		var player = minecraft.player;
		if (text.isEmpty() || player == null) return;

		if (text.startsWith("/")) {
			player.connection.sendCommand(text.substring(1));
		} else {
			player.connection.sendChat(text);
		}
		input.setValue("");
		scroll = 0;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
