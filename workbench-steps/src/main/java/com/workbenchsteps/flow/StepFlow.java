package com.workbenchsteps.flow;

/**
 * Which step the workbench screen is on, and what has been picked so far. Pure state: no Minecraft classes.
 *
 * @param <P> a part of the item
 * @param <O> what that part becomes
 */
public final class StepFlow<P, O> {
    private Step step = Step.ITEM;
    private boolean hasItem;
    private P part;
    private O option;

    public Step step() {
        return step;
    }

    public P part() {
        return part;
    }

    public O option() {
        return option;
    }

    public boolean hasItem() {
        return hasItem;
    }

    /** The item slot changed: an item moves on from step 1; no item always goes back to step 1 and forgets the picks. */
    public void setItemPresent(boolean present) {
        hasItem = present;
        if (!present) {
            step = Step.ITEM;
            part = null;
            option = null;
        } else if (step == Step.ITEM) {
            step = Step.PART;
        }
    }

    public void choosePart(P part) {
        this.part = part;
        this.option = null;
    }

    public void chooseOption(O option) {
        this.option = option;
    }

    public boolean canNext() {
        return switch (step) {
            case PART -> part != null;
            case OPTION -> option != null;
            default -> false;
        };
    }

    public void next() {
        if (canNext()) {
            step = step == Step.PART ? Step.OPTION : Step.MATERIALS;
        }
    }

    public boolean canBack() {
        return step == Step.OPTION || step == Step.MATERIALS;
    }

    /** One step back; going back to the part list forgets the option, going back to the options keeps it. */
    public void back() {
        if (step == Step.MATERIALS) {
            step = Step.OPTION;
        } else if (step == Step.OPTION) {
            step = Step.PART;
            option = null;
        }
    }

    public void crafted() {
        step = Step.DONE;
    }

    public void changeAnotherPart() {
        part = null;
        option = null;
        step = hasItem ? Step.PART : Step.ITEM;
    }
}
