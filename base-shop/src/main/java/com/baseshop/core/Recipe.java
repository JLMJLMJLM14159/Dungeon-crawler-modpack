package com.baseshop.core;

import java.util.List;

/** A recipe as the price engine sees it: each slot lists the items that can fill it. */
public record Recipe(String id, String type, List<List<Option>> slots, String output, int count) {}
