package dev.dankov.trigger;

import java.io.Serializable;

public class TriggerComment implements Serializable
{
    private String owner;
    private String repository;
    private Integer pullRequestNumber;
    private String featureBranch;
    private String targetBranch;
    private String commentId;
    private String commentBody;
    private String runMode;

    public TriggerComment()
    {
        this.owner = null;
        this.repository = null;
        this.pullRequestNumber = null;
        this.featureBranch = null;
        this.targetBranch = null;
        this.commentId = null;
        this.commentBody = null;
        this.runMode = null;
    }

    public String getOwner() { return owner; }
    public String getRepository() { return repository; }
    public Integer getPullRequestNumber() { return pullRequestNumber; }
    public String getFeatureBranch() { return featureBranch; }
    public String getTargetBranch() { return targetBranch; }
    public String getCommentId() { return commentId; }
    public String getCommentBody() { return commentBody; }
    public String getRunMode() { return runMode; }

    public void setOwner(String owner) { this.owner = owner; }
    public void setRepository(String repository) { this.repository = repository; }
    public void setPullRequestNumber(Integer pullRequestNumber) { this.pullRequestNumber = pullRequestNumber; }
    public void setFeatureBranch(String featureBranch) { this.featureBranch = featureBranch; }
    public void setTargetBranch(String targetBranch) { this.targetBranch = targetBranch; }
    public void setCommentId(String commentId) { this.commentId = commentId; }
    public void setCommentBody(String commentBody) { this.commentBody = commentBody; }
    public void setRunMode(String runMode) { this.runMode = runMode; }
}
