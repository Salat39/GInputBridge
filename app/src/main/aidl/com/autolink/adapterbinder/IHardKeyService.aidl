package com.autolink.adapterbinder;

import com.autolink.adapterbinder.IHardKeyCallback;

interface IHardKeyService {
    void registerHardKeyEvent(IHardKeyCallback listener);
    void unregisterHardKeyEvent(IHardKeyCallback listener);
}
