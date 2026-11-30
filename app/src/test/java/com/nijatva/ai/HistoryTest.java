package com.nijatva.ai;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** A follow-up question is only answerable if the earlier turns are in the prompt. */
public class HistoryTest {

    private List<Assistant.Turn> turns(int pairs) {
        List<Assistant.Turn> history = new ArrayList<>();
        for (int i = 0; i < pairs; i++) {
            history.add(new Assistant.Turn(true, "question " + i));
            history.add(new Assistant.Turn(false, "answer " + i));
        }
        return history;
    }

    @Test
    public void chatmlCarriesEarlierTurns() {
        String prompt = PromptFormat.chatml("be brief", "and how does it work?",
                2048, turns(2));
        assertTrue(prompt.contains("<|im_start|>user\nquestion 0"));
        assertTrue(prompt.contains("<|im_start|>assistant\nanswer 0"));
        assertTrue(prompt.indexOf("question 0") < prompt.indexOf("and how does it work?"));
        assertTrue(prompt.endsWith("<|im_start|>assistant\n"));
    }

    @Test
    public void indusCarriesEarlierTurnsWithItsOwnMarkers() {
        String prompt = PromptFormat.indus("be brief", "aur kaise?", 1024, turns(1));
        assertTrue(prompt.contains("<s>\u0909\u092a\u092f\u094b\u0917\u0915\u0930\u094d\u0924\u093e\nquestion 0"));
        assertTrue(prompt.contains("<s>\u0938\u0939\u093e\u092f\u0915\nanswer 0"));
    }

    @Test
    public void noHistoryStillWorks() {
        String prompt = PromptFormat.chatml("be brief", "hello", 2048, null);
        assertTrue(prompt.contains("<|im_start|>user\nhello"));
    }

    @Test
    public void longHistoriesAreTrimmedToTheRecentTurns() {
        String prompt = PromptFormat.chatml("be brief", "now?", 2048, turns(40));
        assertTrue("oldest turns are dropped", !prompt.contains("question 0\n"));
        assertTrue(prompt.contains("question 39"));
    }
}
