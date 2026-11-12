package dev.dankov.trigger;

import hudson.Extension;
import hudson.model.Item;
import hudson.model.ParametersAction;
import hudson.model.CauseAction;
import hudson.model.ParameterValue;
import hudson.model.StringParameterValue;
import hudson.scheduler.CronTabList;
import hudson.triggers.Trigger;
import hudson.triggers.TriggerDescriptor;
import jenkins.model.ParameterizedJobMixIn;
import org.jenkinsci.Symbol;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.kohsuke.stapler.DataBoundConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

public class CommentPollTrigger extends Trigger<WorkflowJob>
{
    private static final Logger logger = LoggerFactory.getLogger(CommentPollTrigger.class);

    private final List<BranchRule> rules;

    @DataBoundConstructor
    public CommentPollTrigger(List<BranchRule> rules) throws IllegalArgumentException
    {
        // Main trigger runs every minute, rules have custom schedules
        super("* * * * *");
        this.rules = rules != null ? rules : Collections.emptyList();
    }

    public List<BranchRule> getRules() { return rules; }

    @Override
    public void run()
    {
        if (job == null) 
        {
            logger.warn("Trigger called from null job, verify configuration.");
            return;
        }
        Calendar now = Calendar.getInstance();

        for (BranchRule rule : rules)
        {
            String ruleId = String.format(
                "%s/%s:%s:%s", 
                rule.getOwner(), 
                rule.getRepository(), 
                rule.getTargetBranches(), 
                rule.getCronSpec()
            );

            try
            {
                CronTabList cron = CronTabList.create(rule.getCronSpec());
                if (cron.check(now))
                {
                    logger.info("Running scheduled checks for rule '{}' (credentials: {}).", ruleId, rule.getCredentialsId());
                    List<String> branchList = Arrays.asList(rule.getTargetBranches().split(","));
                    List<TriggerComment> triggerComments = CommentPoller.findComments(
                        rule.getOwner(), 
                        rule.getRepository(), 
                        branchList,
                        rule.getCredentialsId(),
                        rule.getCommentPrefix(),
                        job
                    );
                    logger.info("Found PR trigger comments: {}.", triggerComments.size());
                    logger.info("Detected comments: {}.", triggerComments);

                    for (var comment : triggerComments) {
                        List<ParameterValue> params = List.of(
                            new StringParameterValue("OWNER", comment.getOwner()),
                            new StringParameterValue("REPOSITORY", comment.getRepository()),
                            new StringParameterValue("BRANCH", comment.getFeatureBranch()),
                            new StringParameterValue("RUN_MODE", comment.getRunMode())
                        );
                        logger.info("Triggering build with params: {}", params);
                        // ParameterizedJobMixIn.scheduleBuild2(
                        //     job, 
                        //     0, 
                        //     new ParametersAction(params), 
                        //     new CauseAction(new MyCommentCause(comment.getUser().getLogin(), pr.getNumber()))
                        // );
                    }
                    
                    // BuildScheduler.triggerPipeline(job, rule.getOwner(), rule.getRepository(), matchedBranch, matchedRunMode);
                }
            } catch (Exception e)
            {
                logger.error("Error for rule '{}': {}", ruleId, e.getMessage());
                e.printStackTrace();
            }
        }
    }

    @Symbol("githubCommentTrigger")
    @Extension
    public static class DescriptorImpl extends TriggerDescriptor
    {
        @Override
        public boolean isApplicable(Item item)
        {
            return item instanceof WorkflowJob;
        }

        @Override
        public String getDisplayName()
        {
            return "DKV PR Trigger Comment";
        }
    }
}
