package com.baseshop.core;

/** One item that can fill a recipe slot, and what it leaves in the grid (null for nothing, e.g. a bucket). */
public record Option(String item, String remainder) {}
