package dev.dankov.trigger;

import hudson.Extension;
import hudson.model.AbstractDescribableImpl;
import hudson.model.Descriptor;
import hudson.model.Queue;
import hudson.model.Item;
import hudson.model.queue.Tasks;
import hudson.security.ACL;
import hudson.util.ListBoxModel;
import jenkins.model.Jenkins;
import com.cloudbees.plugins.credentials.CredentialsProvider;
import com.cloudbees.plugins.credentials.CredentialsMatchers;
import com.cloudbees.plugins.credentials.common.StandardListBoxModel;
import com.cloudbees.plugins.credentials.common.StandardUsernamePasswordCredentials;
import com.cloudbees.plugins.credentials.common.StandardCredentials;
import com.cloudbees.plugins.credentials.domains.URIRequirementBuilder;
import org.jenkinsci.plugins.plaincredentials.StringCredentials;
import org.kohsuke.stapler.verb.POST;
import org.kohsuke.stapler.AncestorInPath;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.QueryParameter;
import java.io.Serializable;

public class BranchRule extends AbstractDescribableImpl<BranchRule> implements Serializable
{
    private final String cronSpec;
    private final String owner;
    private final String repository;
    private final String targetBranches;
    private final String credentialsId;
    private final String commentPrefix;

    @DataBoundConstructor
    public BranchRule(String cronSpec, String owner, String repository, String targetBranches, 
        String credentialsId, String commentPrefix)
    {
        this.cronSpec = cronSpec;
        this.owner = owner;
        this.repository = repository;
        this.targetBranches = targetBranches;
        this.credentialsId = credentialsId;
        this.commentPrefix = commentPrefix;
    }

    public String getCronSpec() { return cronSpec; }
    public String getOwner() { return owner; }
    public String getRepository() { return repository; }
    public String getTargetBranches() { return targetBranches; }
    public String getCredentialsId() { return credentialsId; }
    public String getCommentPrefix() { return commentPrefix; }

    @Extension
    public static class DescriptorImpl extends Descriptor<BranchRule>
    {
        @Override
        public String getDisplayName()
        {
            return "DKV PR Trigger Branch Rule";
        }

        @POST
        public ListBoxModel doFillCredentialsIdItems(@AncestorInPath Item item, @QueryParameter String credentialsId)
        {
            StandardListBoxModel result = new StandardListBoxModel();

            if (item == null)
            {
                if (!Jenkins.get().hasPermission(Jenkins.ADMINISTER))
                {
                    return result.includeCurrentValue(credentialsId);
                }
            } else
            {
                if (!item.hasPermission(Item.EXTENDED_READ) && !item.hasPermission(CredentialsProvider.USE_ITEM))
                {
                    return result.includeCurrentValue(credentialsId);
                }
            }

            return result
                .includeEmptyValue()
                .includeMatchingAs(
                    item instanceof Queue.Task ? Tasks.getAuthenticationOf2((Queue.Task) item) : ACL.SYSTEM2,
                    item,
                    StandardCredentials.class,
                    URIRequirementBuilder.fromUri("https://api.github.com").build(),
                    CredentialsMatchers.anyOf(
                        CredentialsMatchers.instanceOf(StandardUsernamePasswordCredentials.class),
                        CredentialsMatchers.instanceOf(StringCredentials.class)
                    )
                )
                .includeCurrentValue(credentialsId);
        }
    }
}
