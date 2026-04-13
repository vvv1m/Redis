package com.vvv1m.utils;

public interface ILock {

    /**
     * @param timeSec time out number 
     **/
    boolean tryLock(long timeSec);
    void unLock();
}
