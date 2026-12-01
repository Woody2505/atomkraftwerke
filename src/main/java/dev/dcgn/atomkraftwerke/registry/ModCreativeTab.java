package dev.dcgn.atomkraftwerke.registry;

import dev.dcgn.atomkraftwerke.Atomkraftwerke;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Eigener Reiter im Kreativinventar. */
public final class ModCreativeTab {
	public static final CreativeModeTab TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Atomkraftwerke.id("main"),
			FabricCreativeModeTab.builder()
					.title(Component.translatable("itemGroup.atomkraftwerke"))
					.icon(() -> new ItemStack(ModBlocks.REACTOR_CONTROLLER))
					.displayItems((parameters, output) -> {
						for (Block block : ModBlocks.all()) {
							output.accept(block);
						}
					})
					.build());

	private ModCreativeTab() {
	}

	public static void init() {
	}
}
