package com.homework.ui;
import com.homework.domain.User;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.*;
import java.util.ArrayList;
import java.util.List;


public class RegisterJFrame extends BaseJFrame implements ActionListener{
    // 菜单栏相关字段已由 BaseJFrame 统一提供，这里不再重复声明
    JButton jButton1;
    JButton jButton2;

    JTextField jTextField;
    JPasswordField jPasswordField1;
    JPasswordField jPasswordField2;
    public RegisterJFrame() {
    }
    public RegisterJFrame(int width, int height){
        initBaseFrame(width, height, "注册");   // 窗口属性 + 菜单栏 + 内容 + 居中显示，全交给基类
    }
    /** 画注册页内容（原来的 init_all） */
    @Override
    protected void initContent(){
        jButton1 = new UiKit.PrimaryButton("注册");
        jButton2 = UiKit.linkButton("返回登录");
        jButton1.addActionListener(this);
        jButton2.addActionListener(this);

        jTextField = UiKit.textField();
        jPasswordField1 = UiKit.passwordField();
        jPasswordField2 = UiKit.passwordField();
        // 回车等同于点“注册”
        UiKit.submitOnEnter(jTextField, jButton1);
        UiKit.submitOnEnter(jPasswordField1, jButton1);
        UiKit.submitOnEnter(jPasswordField2, jButton1);

        JPanel box = UiKit.formBox();
        box.add(UiKit.title("创建账号"));
        box.add(UiKit.subtitle("设置用户名和密码，开始你的单词计划"));
        box.add(UiKit.gap(14));
        box.add(UiKit.fieldLabel("用户名"));
        box.add(jTextField);
        box.add(UiKit.gap(8));
        box.add(UiKit.fieldLabel("密码"));
        box.add(jPasswordField1);
        box.add(UiKit.gap(8));
        box.add(UiKit.fieldLabel("确认密码"));
        box.add(jPasswordField2);
        box.add(UiKit.gap(14));
        box.add(jButton1);
        box.add(UiKit.gap(10));
        box.add(UiKit.linkRow("已有账号？", jButton2));

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(UiKit.BG);
        content.add(UiKit.brandPanel("单词背诵", "WordMemory", "每日一背 · 积少成多"), BorderLayout.WEST);
        content.add(UiKit.formCenter(box), BorderLayout.CENTER);
        this.setContentPane(content);
    }
    private boolean isDistinct(String name){
        try{
            List<String> userinfolist = readUsersbyline();
            for(String str : userinfolist){
                // 只取用户名：用 indexOf 定位，账号文件里混进坏行时不会数组越界把注册页搞崩
                String username = parseUsername(str);
                // 只要发现有一个人名字跟你要注册的名字一样，立刻返回 true（说明有重复）
                if (username != null && username.equals(name)) {
                    return true;
                }
            }
        }
        catch(IOException e){
            e.printStackTrace();
        }
        // 全部遍历完都没有触碰到上面的 return true，说明没重复，返回 false
        return false;
    }

    /** 从 "username=xx&password=yy" 里只取出用户名；格式不对返回 null（跳过该行）。 */
    private String parseUsername(String line){
        if (line == null) {
            return null;
        }
        String str = line.trim();
        int amp = str.indexOf('&');
        String userPart = (amp >= 0) ? str.substring(0, amp) : str;   // 没有 & 时也尽量把用户名读出来
        int eq = userPart.indexOf('=');
        if (eq < 0) {
            return null;
        }
        String username = userPart.substring(eq + 1).trim();
        return username.isEmpty() ? null : username;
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
    /**
     * 把一行 "username=xx&password=yy" 追加到账号文件。
     *
     * 原来这里自己 try/catch 把 IOException 吞了，外层不管写没写成功都弹“注册成功”，
     * 写盘失败时用户会以为注册好了、下次却登不上。现在改成往外抛，由调用方决定提示什么。
     */
    private void Rigester(String username, String password) throws IOException {
        String line = "username=" + username + "&password=" + password;
        // 先补一个换行：账号文件最后一行可能没有换行符（手改过就会有），
        // 直接 append 会和上一条记录粘成一行，导致新账号读不出来。
        try (BufferedWriter bw = new BufferedWriter(new FileWriter("data/UserInfor.txt", true))) {
            bw.newLine();
            bw.write(line);
        }
    }
    /** 只处理注册页自己的按钮；退出/重新登录/关于我们已由 BaseJFrame 接管 */
    @Override
    protected void onAction(ActionEvent e){
        Object obj = e.getSource();
        String username = jTextField.getText();
        String pass1 = jPasswordField1.getText();
        String pass2 = jPasswordField2.getText();
        if(obj == jButton1){
            if(username.equals("")){
                JOptionPane.showMessageDialog(this, "用户名不能为空");
                return;
            }

            else if(isDistinct(username)){
                JOptionPane.showMessageDialog(this,"已有当前用户名");
                return;
            }
            else if(username.length() < 3 || username.length() > 16){
                JOptionPane.showMessageDialog(this,"用户名长度应在3-16之间");
                return;
            }
            if(pass1.equals("")){
                JOptionPane.showMessageDialog(this, "密码不能为空");
                return;
            }
            else if(pass1.length() < 6|| pass1.length() > 20) {
                JOptionPane.showMessageDialog(this, "密码长度在6-20之间");
                return;
            }
            else if (!pass1.matches("^(?=.*[a-zA-Z])(?=.*\\d)[a-zA-Z\\d]+$")) {
                JOptionPane.showMessageDialog(this, "密码必须由字母和数字组成");
                return;
            }
            else if(!pass1.equals(pass2)){
                JOptionPane.showMessageDialog(this, "两次输入的密码不一致");
                return;
            }
            else{
                try{
                    Rigester(username, pass1);
                    JOptionPane.showMessageDialog(this,"注册成功");
                }
                catch(IOException Err){
                    // 写盘失败要说清楚，不能再假装注册成功
                    Err.printStackTrace();
                    JOptionPane.showMessageDialog(this,
                            "注册失败：账号信息没能写入文件。\n" + Err.getMessage(),
                            "注册失败", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
        else if(obj == jButton2){
            this.dispose();
            new LoginJFrame(600, 450);
            System.out.println("返回");
        }
    }


}
