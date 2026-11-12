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
import java.util.regex.Pattern;
import java.util.regex.Matcher;

public class CommentPoller
{
    private static final Logger logger = LoggerFactory.getLogger(CommentPoller.class);

    public static List<TriggerComment> findComments(String owner, String repository, List<String> branchList, 
        String credentialsId, String commentPrefix, Item job) throws IOException
    {
        GitHub githubClient = createGitHubClient(job, credentialsId);
        GHRepository repo = githubClient.getRepository(String.format("%s/%s", owner, repository));

        String pattern = String.format("^%s:(\\w{1,})$", commentPrefix);
        List<TriggerComment> triggerComments = List.of();

        prLoop:
        for (GHPullRequest pr : repo.getPullRequests(GHIssueState.OPEN))
        {
            if (!branchList.contains(pr.getBase().getRef()))
            {
                continue prLoop;
            }

            commentLoop:
            for (GHIssueComment comment : pr.getComments())
            {
                for (GHReaction reaction : comment.listReactions().toList())
                {
                    if (reaction.getContent() == ReactionContent.PLUS_ONE)
                    {
                        continue commentLoop;
                    }
                }

                String body = comment.getBody();
                Matcher m = Pattern.compile(pattern, Pattern.CASE_INSENSITIVE).matcher(body);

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
                    comment.createReaction(ReactionContent.PLUS_ONE);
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
