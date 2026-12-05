package dev.dankov.trigger;

import hudson.model.Cause;
import org.kohsuke.stapler.export.Exported;
import java.util.Objects;

public class CommentPollTriggerCause extends Cause
{
    private final String reason;

    public CommentPollTriggerCause(String triggerComment)
    {
        this.reason = String.format("Trigger comment: '%s'", triggerComment);
    }

    @Exported(visibility = 3)
    public String getReason()
    {
        return reason;
    }

    @Override
    public String getShortDescription()
    {
        return "Triggered by DKV Trigger Plugin: " + reason;
    }

    @Override
    public boolean equals(Object o)
    {
        if (this == o) 
        {
            return true;
        }
        if (o == null || getClass() != o.getClass()) 
        {
            return false;
        }
        CommentPollTriggerCause that = (CommentPollTriggerCause) o;
        return Objects.equals(reason, that.reason);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(reason);
    }
}
