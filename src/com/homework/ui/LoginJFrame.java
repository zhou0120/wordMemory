package com.homework.ui;
import com.homework.domain.User;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyListener;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

public class LoginJFrame extends BaseJFrame implements KeyListener {
    // 菜单栏相关字段（jMenuBar / jMenu / jMenuItem1 / jMenuItem2 / aboutItem）已由 BaseJFrame 统一提供，这里不再重复声明
    ArrayList<User> users = new ArrayList<>();
    JButton jButton1;
    JButton jButton2;
    JTextField jTextField;
    JPasswordField jPasswordField;
    public LoginJFrame(){
    }
    public LoginJFrame(int width, int height){
        // 读取用户信息
        try{
            readUserInfo();
        }
        catch (IOException e){
            e.printStackTrace();
        }
        // 窗口尺寸/标题/菜单栏/居中/显示 全部交给基类；内容由下面的 initContent() 画
        initBaseFrame(width, height, "登录");
    }

    private void readUserInfo() throws IOException {
        List<String> userinfolist = readUsersbyline();
        for(String str : userinfolist){
            // 原来这里直接 parts[0]/parts[1]/split("=")[1]：
            // 只要账号文件里混进一行手改坏的记录（比如少了 & 或 =），
            // 就会抛 ArrayIndexOutOfBoundsException，登录页构造函数直接崩掉、程序打不开。
            // 现在改成“解析不出来就跳过这一行”，坏行只影响它自己。
            User user = parseUser(str);
            if (user != null) {
                users.add(user);
            }
        }
        System.out.println(users);
    }

    /**
     * 把一行 "username=xx&password=yy" 解析成 User。
     * 用 indexOf 定位，不做 split，字段里带有空串也只会被判定为格式不对，不会数组越界。
     *
     * @return 解析失败（缺 & 、缺 = 或用户名为空）时返回 null
     */
    private User parseUser(String line) {
        if (line == null) {
            return null;
        }
        String str = line.trim();
        int amp = str.indexOf('&');                 // & 之前是用户名段，之后是密码段
        if (amp <= 0) {
            System.err.println("[LoginJFrame] 账号行格式不对，已跳过: " + str);
            return null;
        }
        String userPart = str.substring(0, amp);    // username=xx
        String passPart = str.substring(amp + 1);   // password=yy

        int eqUser = userPart.indexOf('=');
        int eqPass = passPart.indexOf('=');
        if (eqUser < 0 || eqPass < 0) {
            System.err.println("[LoginJFrame] 账号行缺少 = ，已跳过: " + str);
            return null;
        }
        String username = userPart.substring(eqUser + 1).trim();
        String password = passPart.substring(eqPass + 1).trim();
        if (username.isEmpty()) {
            System.err.println("[LoginJFrame] 用户名为空，已跳过: " + str);
            return null;
        }
        return new User(username, password);
    }
    private List<String> readUsersbyline() throws IOException {
        List<String> strlist = new ArrayList<>();
        BufferedReader br = new BufferedReader(new FileReader("data/UserInfor.txt"));
        String line;
        while((line = br.readLine())!=null){
            if(line.trim().isEmpty())continue;
            strlist.add(line);
//            String[] parts = line.split("&");
//            String userstr = parts[0];
//            String passwordstr = parts[1];
//            String username = userstr.split("=")[1];
//            String password = passwordstr.split("=")[1];
//            users.add()
        }
        return strlist;
    }

    /** 画登录页内容（原来的 init_all，已去掉里面的 initMenu：菜单栏现在由基类建） */
    @Override
    protected void initContent(){
        // 主按钮“登录”、文字链接“立即注册”
        jButton1 = new UiKit.PrimaryButton("登录");
        jButton2 = UiKit.linkButton("立即注册");
        jButton1.addActionListener(this);
        jButton2.addActionListener(this);

        // 圆角输入框
        jTextField = UiKit.textField();
        jPasswordField = UiKit.passwordField();
        // 回车等同于点“登录”，走的是同一个 actionPerformed
        UiKit.submitOnEnter(jTextField, jButton1);
        UiKit.submitOnEnter(jPasswordField, jButton1);

        JPanel box = UiKit.formBox();
        box.add(UiKit.title("欢迎回来"));
        box.add(UiKit.subtitle("登录后继续你的单词计划"));
        box.add(UiKit.gap(24));
        box.add(UiKit.fieldLabel("用户名"));
        box.add(jTextField);
        box.add(UiKit.gap(14));
        box.add(UiKit.fieldLabel("密码"));
        box.add(jPasswordField);
        box.add(UiKit.gap(24));
        box.add(jButton1);
        box.add(UiKit.gap(14));
        box.add(UiKit.linkRow("还没有账号？", jButton2));

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(UiKit.BG);
        content.add(UiKit.brandPanel("单词背诵", "WordMemory", "每日一背 · 积少成多"), BorderLayout.WEST);
        content.add(UiKit.formCenter(box), BorderLayout.CENTER);
        this.setContentPane(content);
    }
    /** 只处理登录页自己的按钮；退出/重新登录/关于我们已由 BaseJFrame 接管 */
    @Override
    protected void onAction(ActionEvent e){
        Object obj = e.getSource();
        if (obj == jButton1) {
            String username = jTextField.getText();
            if(username.equals("")) {
                JOptionPane.showMessageDialog(this, "用户名不能为空");
                return;
            }
            String password = new String(jPasswordField.getPassword());
            if(password.equals("")) {
                JOptionPane.showMessageDialog(this, "密码不能为空");
                return;
            }
            if(users.contains(new User(username, password))){

                JOptionPane.showMessageDialog(this, "登录成功");
                this.dispose();
                new MainJFrame(1000, 700, username);

            }
            else{
                JOptionPane.showMessageDialog(this, "用户名或密码错误");
                return;
            }
        } else if (obj == jButton2) {
            this.dispose();
            new RegisterJFrame(600, 450);
            System.out.println("注册");
        }
    }
    @Override
    public void keyTyped(KeyEvent e) {
    }
    @Override
    public void keyPressed(KeyEvent e) {
    }
    @Override
    public void keyReleased(KeyEvent e) {
    }
}
