package com.homework.Service;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import com.homework.domain.Word;

public class SpellService {
    private List<Word> wordList;
    BufferedReader br;
    public SpellService() {

    }
    public SpellService(String filePath){
        wordList = new ArrayList<>();
        this.loadWords(filePath);
    }
    /** 直接用现成的单词列表（多个词库合并后背诵时用）。 */
    public SpellService(List<Word> words){
        this.wordList = (words == null) ? new ArrayList<>() : words;
    }
    private void loadWords(String filePath) {
        try{
            br = new BufferedReader(new FileReader(filePath));
            String line;
            while((line = br.readLine()) != null){
                // 1. 先过滤掉空行
                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] parts = line.split(",");
                // 2. 判断切分出来的数组长度是否足够
                if (parts.length >= 3) {
                    // 去掉前后空格，防止出现 " apple " 这种带空格的单词
                    String word = parts[0].trim();
                    String phonetic = parts[1].trim();
                    String translate = parts[2].trim();
                    wordList.add(new Word(word, phonetic, translate));
                } else {
                    // 长度不够，控制台报个警告，跳过这一行
                    System.err.println("格式错误，跳过行: " + line);
                }
            }
        }
        catch (IOException e) {
            e.printStackTrace();
        }
        finally {
            if(br != null)try {br.close();} catch (IOException e) {e.printStackTrace();}
        }
    }
    public Word findWord(int index){
        return wordList.get(index);
    }

    public int getTotalCount(){
        return wordList.size();
    }
}
