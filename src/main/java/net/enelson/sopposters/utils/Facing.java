package net.enelson.sopposters.utils;

public enum Facing {
	DOWN(0), UP(1), NORTH(2), SOUTH(3), WEST(4), EAST(5);
	
	private int number;
	
	Facing(int number) {
		this.number = number;
	}

	public int getNumber() {
		return this.number;
	}
}

