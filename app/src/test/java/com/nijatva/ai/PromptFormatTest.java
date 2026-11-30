package com.nijatva.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The two prompt shapes are the contract with the model; pin them down exactly. */
public class PromptFormatTest {

    @Test
    public void chatmlCarriesASystemTurn() {
        String prompt = PromptFormat.chatml("be brief", "summarise this", 2048);
        assertTrue(prompt.startsWith("<|im_start|>system\nbe brief<|im_end|>"));
        assertTrue(prompt.contains("<|im_start|>user\nsummarise this<|im_end|>"));
        assertTrue(prompt.endsWith("<|im_start|>assistant\n"));
    }

    @Test
    public void indusUsesItsOwnMarkersAndNoSystemRole() {
        String prompt = PromptFormat.indus("be brief", "summarise this", 1024);
        assertTrue(prompt.startsWith("<s>\u0909\u092a\u092f\u094b\u0917\u0915\u0930\u094d\u0924\u093e\n"));
        assertTrue(prompt.endsWith("<s>\u0938\u0939\u093e\u092f\u0915\n"));
        assertTrue(prompt.contains("</s>"));
        assertTrue("system prompt is folded into the user turn", prompt.contains("[\u0928\u093f\u0930\u094d\u0926\u0947\u0936] be brief"));
        assertTrue(prompt.indexOf("be brief") < prompt.indexOf("summarise this"));
    }

    @Test
    public void indusBudgetIsSmallerBecauseItsContextIs() {
        assertTrue(PromptFormat.budgetFor(1024) < PromptFormat.budgetFor(2048));
        assertEquals(1152, PromptFormat.budgetFor(1024));
    }

    @Test
    public void longTextKeepsBothEndsAndDropsTheMiddle() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 500; i++) {
            text.append("line ").append(i).append(" ");
        }
        String fitted = PromptFormat.fit(text.toString(), 200);
        assertTrue(fitted.startsWith("line 0"));
        assertTrue(fitted.contains("middle trimmed"));
        assertTrue(fitted.length() < text.length());
    }
}
