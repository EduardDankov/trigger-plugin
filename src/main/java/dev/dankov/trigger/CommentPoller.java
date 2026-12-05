package dev.dankov.trigger;

import com.cloudbees.plugins.credentials.CredentialsMatchers;
import com.cloudbees.plugins.credentials.CredentialsProvider;
import com.cloudbees.plugins.credentials.common.StandardCredentials;
import com.cloudbees.plugins.credentials.common.StandardUsernamePasswordCredentials;
import com.cloudbees.plugins.credentials.domains.URIRequirementBuilder;
import hudson.model.Item;
import hudson.security.ACL;
import hudson.util.Secret;
import org.jenkinsci.plugins.plaincredentials.StringCredentials;
import org.kohsuke.github.GitHub;
import org.kohsuke.github.GitHubBuilder;
import org.kohsuke.github.GHRepository;
import org.kohsuke.github.GHPullRequest;
import org.kohsuke.github.GHIssueComment;
import org.kohsuke.github.GHIssueState;
import org.kohsuke.github.GHReaction;
import org.kohsuke.github.ReactionContent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.ArrayList;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

public class CommentPoller
{
    private static final Logger logger = LoggerFactory.getLogger(CommentPoller.class);

    public static List<TriggerComment> findComments(String owner, String repository, List<String> branchList, 
        String credentialsId, String commentPrefix, Item job) throws Exception
    {
        GitHub githubClient = createGitHubClient(job, credentialsId);
        GHRepository repo = githubClient.getRepository(String.format("%s/%s", owner, repository));

        String patternString = String.format("^%s:(\\w{1,})$", commentPrefix);
        Pattern pattern = Pattern.compile(patternString, Pattern.CASE_INSENSITIVE);
        List<TriggerComment> triggerComments = new ArrayList<>();

        prLoop:
        for (GHPullRequest pr : repo.getPullRequests(GHIssueState.OPEN))
        {
            logger.info("Found PR #{}, checking target branch...", pr.getNumber());
            if (!branchList.contains(pr.getBase().getRef()))
            {
                logger.info("Skipping PR #{}: unsupported target branch.", pr.getNumber());
                continue prLoop;
            }
            logger.info("PR #{} into {}, checking comments...", pr.getNumber(), pr.getBase().getRef());

            commentLoop:
            for (GHIssueComment comment : pr.getComments())
            {
                String body = comment.getBody();
                logger.info("Found PR comment '{}', checking reactions...", body);
                for (GHReaction reaction : comment.listReactions().toList())
                {
                    if (reaction.getContent() == ReactionContent.ROCKET)
                    {
                        logger.info("Comment '{}' has already been triggered, skipping.", body);
                        continue commentLoop;
                    }
                }
                logger.info("Comment '{}' has not been triggered before, checking for trigger...", body);

                Matcher m = pattern.matcher(body);

                if (m.find())
                {
                    TriggerComment triggerComment = new TriggerComment();
                    triggerComment.setOwner(owner);
                    triggerComment.setRepository(repository);
                    triggerComment.setPullRequestNumber(pr.getNumber());
                    triggerComment.setFeatureBranch(pr.getHead().getRef());
                    triggerComment.setTargetBranch(pr.getBase().getRef());
                    triggerComment.setCommentBody(body);
                    triggerComment.setRunMode(m.group(1).toUpperCase());
                    triggerComments.add(triggerComment);

                    logger.info("Found trigger comment in branch {} (run mode: {})", 
                        triggerComment.getFeatureBranch(), triggerComment.getRunMode());
                    comment.createReaction(ReactionContent.ROCKET);
                } else
                {
                    logger.info("Comment '{}' is not a trigger comment, skipping.", body);
                }
            }
        }
        return triggerComments;
    }

    private static GitHub createGitHubClient(Item job, String credentialsId) throws IOException
    {
        StandardCredentials credentials = CredentialsMatchers.firstOrNull(
            CredentialsProvider.lookupCredentialsInItem(
                StandardCredentials.class,
                job,
                ACL.SYSTEM2,
                URIRequirementBuilder.fromUri("https://api.github.com").build()
            ),
            CredentialsMatchers.withId(credentialsId)
        );

        if (credentials == null)
        {
            String message = String.format("Cannot find credentials with ID: %s", credentialsId);
            logger.error(message);
            throw new IOException(message);
        }

        GitHubBuilder builder = new GitHubBuilder().withEndpoint("https://api.github.com");

        if (credentials instanceof StandardUsernamePasswordCredentials)
        {
            StandardUsernamePasswordCredentials up = (StandardUsernamePasswordCredentials) credentials;
            String token = Secret.toString(up.getPassword());
            builder.withAppInstallationToken(token);
        } else if (credentials instanceof StringCredentials)
        {
            StringCredentials sc = (StringCredentials) credentials;
            String token = Secret.toString(sc.getSecret());
            builder.withOAuthToken(token);
        } else
        {
            String message = String.format("Unsupported credential type: %s", credentials.getClass().getName());
            logger.error(message);
            throw new IOException(message);
        }

        return builder.build();
    }
}
