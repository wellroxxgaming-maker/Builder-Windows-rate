package com.example.bridge;

interface IWellRoxxShellService {
    void destroy() = 16777114;
    String execCommand(String command) = 1;
    int getShellUid() = 2;
}
