package dev.dankov.trigger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class CommentPoller
{
    private static final Logger logger = LoggerFactory.getLogger(CommentPoller.class);

    public static List<TriggerComment> findComments(String owner, String repository, List<String> branchList, 
        String credentialsId, String commentPrefix)
    {
        return List.of();
    }
}
