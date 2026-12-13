package com.homework;

import com.homework.ui.LoginJFrame;

/**
 * 程序入口。
 *
 * 说明：原来这里还有 import com.sun.tools.javac.Main; ，
 * 那是 JDK 编译器自己用的内部类（不在 java.* 公开 API 里），
 * 既没有用到，在只装了 JRE 或模块化运行的环境下还会直接报错，所以删掉。
 */
public class App {
    public static void main(String[] args) {
        // 启动后只开登录页；注册、主页、拼写、错题复习都由用户操作时再打开
        new LoginJFrame(600, 450);
    }
}