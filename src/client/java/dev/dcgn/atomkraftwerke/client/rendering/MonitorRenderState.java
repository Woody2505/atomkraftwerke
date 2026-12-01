package dev.dcgn.atomkraftwerke.client.rendering;

import dev.dcgn.atomkraftwerke.client.screens.ScreenFrame;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

/** Render-Zustand eines Monitors; nur der Master einer Monitorwand trägt einen Bildschirminhalt. */
public class MonitorRenderState extends BlockEntityRenderState {
	public Direction facing = Direction.NORTH;
	public boolean master;
	public int wallWidth;
	public int wallHeight;
	public @Nullable ScreenFrame frame;
	public boolean simplified;
}
