package com.player.core.utils;

import java.util.*;

public class RandomQnA {

    private static final List<String> QUESTIONS = Arrays.asList(
            "What do you think about this?",
            "How would you explain this?",
            "Why does this matter?",
            "What stands out to you here?",
            "How would you approach this situation?",
            "What's your first reaction?",
            "How could this be improved?",
            "What lesson can be learned from this?",
            "What would you do differently?",
            "How would you summarize this?",
            "What is your opinion on this?",
            "What do you find most interesting here?",
            "What is the key takeaway?",
            "How does this affect things overall?",
            "What would be a better alternative?",
            "How important is this to you?",
            "What would you change about it?",
            "How do you interpret this?",
            "What could be the next step?",
            "What does this make you think about?"
    );

    private static final List<String> ANSWERS = Arrays.asList(
            "I think it depends on the situation.",
            "There are multiple ways to look at it.",
            "It's something worth considering carefully.",
            "I don't think there's only one correct answer.",
            "It could be seen as both positive and negative.",
            "It makes sense from a certain perspective.",
            "It probably varies from person to person.",
            "I would say it requires more thought.",
            "There's definitely room for improvement.",
            "It highlights an interesting point.",
            "It shows how complex things can be.",
            "I believe it's not as simple as it seems.",
            "It could work well in the right context.",
            "It's open to interpretation.",
            "It raises some good questions.",
            "It's hard to judge without more details.",
            "I'd approach it with caution.",
            "It might turn out better than expected.",
            "It reminds me that every situation is unique.",
            "I think it ultimately comes down to personal choice."
    );

    private static final Random RAND = new Random();

    public static String getRandomQuestion() {
        return QUESTIONS.get(RAND.nextInt(QUESTIONS.size()));
    }

    public static String getRandomAnswer() {
        return ANSWERS.get(RAND.nextInt(ANSWERS.size()));
    }
}

