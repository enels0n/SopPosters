package net.enelson.sopposters.creator;

import org.bukkit.inventory.EquipmentSlot;

public class PendingCreatorPlacement {

	private final CreatorFrameData data;
	private final EquipmentSlot hand;

	public PendingCreatorPlacement(CreatorFrameData data, EquipmentSlot hand) {
		this.data = data;
		this.hand = hand;
	}

	public CreatorFrameData getData() {
		return this.data;
	}

	public EquipmentSlot getHand() {
		return this.hand;
	}
}
