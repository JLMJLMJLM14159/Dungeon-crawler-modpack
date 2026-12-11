package com.workbenchsteps.flow;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class StepFlowTest {
    private StepFlow<String, String> atMaterials() {
        StepFlow<String, String> f = new StepFlow<>();
        f.setItemPresent(true);
        f.choosePart("blade");
        f.next();
        f.chooseOption("katana");
        f.next();
        return f;
    }

    @Test
    void startsAtItem() {
        StepFlow<String, String> f = new StepFlow<>();
        assertEquals(Step.ITEM, f.step());
        assertFalse(f.hasItem());
    }

    @Test
    void itemPresentGoesToPart() {
        StepFlow<String, String> f = new StepFlow<>();
        f.setItemPresent(true);
        assertEquals(Step.PART, f.step());
    }

    @Test
    void nextNeedsPart() {
        StepFlow<String, String> f = new StepFlow<>();
        f.setItemPresent(true);
        assertFalse(f.canNext());
        f.choosePart("blade");
        assertTrue(f.canNext());
        f.next();
        assertEquals(Step.OPTION, f.step());
        assertEquals("blade", f.part());
    }

    @Test
    void nextNeedsOption() {
        StepFlow<String, String> f = new StepFlow<>();
        f.setItemPresent(true);
        f.choosePart("blade");
        f.next();
        assertFalse(f.canNext());
        f.chooseOption("katana");
        f.next();
        assertEquals(Step.MATERIALS, f.step());
        assertEquals("katana", f.option());
    }

    @Test
    void backFromOptionKeepsPart() {
        StepFlow<String, String> f = new StepFlow<>();
        f.setItemPresent(true);
        f.choosePart("blade");
        f.next();
        f.chooseOption("katana");
        f.back();
        assertEquals(Step.PART, f.step());
        assertEquals("blade", f.part());
        assertNull(f.option());
    }

    @Test
    void backFromMaterialsKeepsOption() {
        StepFlow<String, String> f = atMaterials();
        f.back();
        assertEquals(Step.OPTION, f.step());
        assertEquals("katana", f.option());
    }

    @Test
    void itemRemovedResetsToItemStep() {
        StepFlow<String, String> f = atMaterials();
        f.setItemPresent(false);
        assertEquals(Step.ITEM, f.step());
        assertNull(f.part());
        assertNull(f.option());
    }

    @Test
    void craftedThenChangeAnother() {
        StepFlow<String, String> f = atMaterials();
        f.crafted();
        assertEquals(Step.DONE, f.step());
        f.changeAnotherPart();
        assertEquals(Step.PART, f.step());
        assertNull(f.part());
        assertNull(f.option());
    }

    @Test
    void cannotBackFromItem() {
        StepFlow<String, String> f = new StepFlow<>();
        assertFalse(f.canBack());
        f.back();
        assertEquals(Step.ITEM, f.step());
    }

    @Test
    void itemPresentAgainDoesNotResetProgress() {
        StepFlow<String, String> f = atMaterials();
        f.setItemPresent(true);
        assertEquals(Step.MATERIALS, f.step());
    }
}
