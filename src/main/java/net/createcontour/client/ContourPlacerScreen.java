package net.createcontour.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import net.createcontour.config.ContourRules;
import net.createcontour.item.ContourBlockItem;
import net.createcontour.item.ContourPlacerItem;
import net.createcontour.network.PlacerSelectPayload;
import net.createcontour.registry.ContourRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/**
 * The rear display of the Contour Placer: every shape in a grid, a search
 * box that has the keyboard from the start, and the shapes used last.
 * Picking one sends a request the server validates; the screen never
 * writes to the item itself.
 */
public final class ContourPlacerScreen extends Screen {

	private static final int COLS = 9, ROWS = 5, CELL = 20;
	private static final int PANEL_W = COLS * CELL + 22, PANEL_H = 188;
	private static final int GRID_X = 8, GRID_Y = 42;
	private static final int RECENT_Y = GRID_Y + ROWS * CELL + 18;

	/** Shapes picked since the game started, latest first. */
	private static final Deque<Item> RECENT = new ArrayDeque<>();

	private final List<ItemStack> all = new ArrayList<>();
	private final List<ItemStack> shown = new ArrayList<>();
	private Item selected;
	private EditBox search;
	private int scroll; // first visible row
	private boolean draggingBar;
	private int left, top;

	public ContourPlacerScreen() {
		super(Component.translatable("create_contour.placer.title"));
		for (var holder : ContourRegistries.ITEMS.getEntries())
			if (holder.get() instanceof ContourBlockItem shape
				&& ContourRules.isShapeAllowed(shape.getBlock()))
				all.add(new ItemStack(holder.get()));
		RECENT.removeIf(item -> all.stream().noneMatch(s -> s.is(item)));
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null)
			for (InteractionHand hand : InteractionHand.values()) {
				ItemStack held = mc.player.getItemInHand(hand);
				if (held.getItem() instanceof ContourPlacerItem) {
					selected = ContourPlacerItem.selectedBlock(held).asItem();
					break;
				}
			}
	}

	/** Remembers a pick; the pick-block key uses it too. */
	static void remember(Item shape) {
		RECENT.remove(shape);
		RECENT.addFirst(shape);
		while (RECENT.size() > COLS)
			RECENT.removeLast();
	}

	@Override
	protected void init() {
		left = (width - PANEL_W) / 2;
		top = (height - PANEL_H) / 2;
		String typed = search == null ? "" : search.getValue();
		search = new EditBox(font, left + GRID_X, top + 20,
			COLS * CELL - 2, 16,
			Component.translatable("create_contour.placer.search"));
		search.setHint(Component.translatable("create_contour.placer.search")
			.withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
		search.setMaxLength(40);
		search.setValue(typed);
		search.setResponder(s -> filter());
		addRenderableWidget(search);
		setInitialFocus(search);
		filter();
		for (int i = 0; i < shown.size(); i++)
			if (shown.get(i).is(selected))
				scroll = net.minecraft.util.Mth.clamp(i / COLS - ROWS / 2, 0, maxScroll());
	}

	/** 1.20.1 text boxes blink their cursor only when ticked. */
	@Override
	public void tick() {
		search.tick();
	}

	/** Every typed word must appear in the shape's name or id. */
	private void filter() {
		String[] words = search.getValue().toLowerCase(Locale.ROOT)
			.trim().split("\\s+");
		shown.clear();
		next:
		for (ItemStack s : all) {
			String name = s.getHoverName().getString().toLowerCase(Locale.ROOT)
				+ " " + BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
			for (String w : words)
				if (!name.contains(w))
					continue next;
			shown.add(s);
		}
		scroll = 0;
	}

	private int maxScroll() {
		return Math.max(0, (shown.size() + COLS - 1) / COLS - ROWS);
	}

	// The panel is background: widgets such as the search box go on top.
	@Override
	public void renderBackground(GuiGraphics gg) {
		super.renderBackground(gg);
		gg.fill(left, top, left + PANEL_W, top + PANEL_H, 0xF0181820);
		gg.renderOutline(left, top, PANEL_W, PANEL_H, 0xFF9090A8);
	}

	@Override
	public void render(GuiGraphics gg, int mouseX, int mouseY, float partial) {
		// 1.20.1 Screen.render does not draw the background itself
		// (1.20.2+ does), so dim the world first like main's build.
		renderBackground(gg);
		super.render(gg, mouseX, mouseY, partial);
		gg.drawCenteredString(font, title, left + PANEL_W / 2, top + 7,
			0xFFE8E8F0);
		for (int cell = 0; cell < ROWS * COLS; cell++) {
			int i = scroll * COLS + cell;
			if (i < shown.size())
				slot(gg, left + GRID_X + cell % COLS * CELL,
					top + GRID_Y + cell / COLS * CELL, shown.get(i));
		}
		if (shown.isEmpty())
			gg.drawCenteredString(font, Component.translatable(
				"create_contour.placer.no_match"), left + PANEL_W / 2,
				top + GRID_Y + ROWS * CELL / 2 - 4, 0xFF9A9AB0);
		if (maxScroll() > 0) {
			int x = left + PANEL_W - 10, y = top + GRID_Y;
			gg.fill(x, y, x + 5, y + barHeight(), 0xFF2A2A38);
			int ty = y + (barHeight() - thumb()) * scroll / maxScroll();
			gg.fill(x, ty, x + 5, ty + thumb(), 0xFF8080A0);
		}
		gg.drawString(font, Component.translatable(
			"create_contour.placer.recent"), left + GRID_X,
			top + RECENT_Y - 11, 0xFF9A9AB0);
		int c = 0;
		for (Item item : RECENT)
			slot(gg, left + GRID_X + c++ * CELL, top + RECENT_Y,
				new ItemStack(item));
		if (RECENT.isEmpty())
			gg.drawString(font, Component.translatable(
				"create_contour.placer.pick_hint"), left + GRID_X,
				top + RECENT_Y + 5, 0xFF6A6A80);
		ItemStack over = shapeAt(mouseX, mouseY);
		if (!over.isEmpty())
			gg.renderTooltip(font, over.getHoverName(), mouseX, mouseY);
	}

	private int barHeight() {
		return ROWS * CELL - 2;
	}

	private int thumb() {
		return Math.max(12, barHeight() * ROWS / (maxScroll() + ROWS));
	}

	private void slot(GuiGraphics gg, int x, int y, ItemStack shape) {
		gg.fill(x, y, x + 18, y + 18, 0xFF2A2A38);
		gg.renderOutline(x, y, 18, 18,
			shape.is(selected) ? 0xFFFFD75E : 0xFF50506A);
		gg.renderItem(shape, x + 1, y + 1);
	}

	private ItemStack shapeAt(double mx, double my) {
		int x = (int) Math.floor(mx) - left - GRID_X;
		if (x < 0 || x >= COLS * CELL || x % CELL >= 18)
			return ItemStack.EMPTY;
		int c = x / CELL;
		int y = (int) Math.floor(my) - top - GRID_Y;
		if (y >= 0 && y < ROWS * CELL && y % CELL < 18) {
			int i = (scroll + y / CELL) * COLS + c;
			return i < shown.size() ? shown.get(i) : ItemStack.EMPTY;
		}
		y = (int) Math.floor(my) - top - RECENT_Y;
		return y >= 0 && y < 18 && c < RECENT.size()
			? new ItemStack(List.copyOf(RECENT).get(c)) : ItemStack.EMPTY;
	}

	private void pick(ItemStack shape) {
		remember(shape.getItem());
		net.createcontour.network.ContourNetwork.sendToServer(new PlacerSelectPayload(
			BuiltInRegistries.ITEM.getKey(shape.getItem())));
		onClose();
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0) {
			ItemStack shape = shapeAt(mx, my);
			if (!shape.isEmpty()) {
				pick(shape);
				return true;
			}
			if (maxScroll() > 0 && mx >= left + PANEL_W - 11
				&& mx < left + PANEL_W - 4 && my >= top + GRID_Y
				&& my < top + GRID_Y + barHeight()) {
				draggingBar = true;
				dragBar(my);
				return true;
			}
		}
		return super.mouseClicked(mx, my, button);
	}

	private void dragBar(double my) {
		double at = (my - top - GRID_Y - thumb() / 2.0)
			/ Math.max(1, barHeight() - thumb());
		scroll = net.minecraft.util.Mth.clamp((int) Math.round(at * maxScroll()), 0, maxScroll());
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx,
		double dy) {
		if (draggingBar) {
			dragBar(my);
			return true;
		}
		return super.mouseDragged(mx, my, button, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button) {
		draggingBar = false;
		return super.mouseReleased(mx, my, button);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sy) {
		scroll = net.minecraft.util.Mth.clamp(scroll - (int) Math.signum(sy), 0, maxScroll());
		return true;
	}

	/** Enter takes the first match, so "sl" Enter is a slab. */
	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)
			&& !shown.isEmpty()) {
			pick(shown.get(0));
			return true;
		}
		return super.keyPressed(key, scan, modifiers);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
