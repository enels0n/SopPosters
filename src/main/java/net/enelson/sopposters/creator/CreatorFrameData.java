package net.enelson.sopposters.creator;

public class CreatorFrameData {

	private final String posterId;
	private final String actionName;

	public CreatorFrameData(String posterId, String actionName) {
		this.posterId = posterId;
		this.actionName = actionName;
	}

	public String getPosterId() {
		return this.posterId;
	}

	public String getActionName() {
		return this.actionName;
	}
}
