package com.locktransfer.common.exception;

import lombok.Getter;

import java.util.List;

@Getter
public class LockAcquireException extends RuntimeException {

    private final String scene;
    private final List<String> lockKeys;

    public LockAcquireException(String scene, List<String> lockKeys) {
        super("acquire distributed lock failed, scene=" + scene + ", keys=" + lockKeys);
        this.scene = scene;
        this.lockKeys = lockKeys;
    }
}
