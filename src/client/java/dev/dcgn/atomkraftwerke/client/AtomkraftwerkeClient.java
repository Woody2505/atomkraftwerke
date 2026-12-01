package dev.dcgn.atomkraftwerke.client;

import dev.dcgn.atomkraftwerke.client.rendering.MonitorBlockEntityRenderer;
import dev.dcgn.atomkraftwerke.networking.PlantHistoryPayload;
import dev.dcgn.atomkraftwerke.networking.PlantSnapshotPayload;
import dev.dcgn.atomkraftwerke.registry.ModBlockEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

/** Einstiegspunkt auf dem Client: Netzwerkempfang, Datencache und Monitor-Renderer. */
public class AtomkraftwerkeClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(PlantSnapshotPayload.TYPE,
				(payload, context) -> ClientPlantCache.accept(payload.snapshot()));
		ClientPlayNetworking.registerGlobalReceiver(PlantHistoryPayload.TYPE,
				(payload, context) -> ClientPlantCache.acceptHistory(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientPlantCache.clear());
		BlockEntityRendererRegistry.register(ModBlockEntities.MONITOR, MonitorBlockEntityRenderer::new);
	}
}
