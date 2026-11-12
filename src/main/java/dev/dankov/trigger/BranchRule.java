package dev.dankov.trigger;

import hudson.Extension;
import hudson.model.AbstractDescribableImpl;
import hudson.model.Descriptor;
import org.kohsuke.stapler.DataBoundConstructor;

public class BranchRule extends AbstractDescribableImpl<BranchRule>
{
    private final String cronSpec;
    private final String owner;
    private final String repository;
    private final String targetBranches;

    @DataBoundConstructor
    public BranchRule(String cronSpec, String owner, String repository, String targetBranches)
    {
        this.cronSpec = cronSpec;
        this.owner = owner;
        this.repository = repository;
        this.targetBranches = targetBranches;
    }

    public String getCronSpec() { return cronSpec; }
    public String getOwner() { return owner; }
    public String getRepository() { return repository; }
    public String getTargetBranches() { return targetBranches; }

    @Extension
    public static class DescriptorImpl extends Descriptor<BranchRule>
    {
        @Override
        public String getDisplayName()
        {
            return "DKV PR Trigger Branch Rule";
        }
    }
}
