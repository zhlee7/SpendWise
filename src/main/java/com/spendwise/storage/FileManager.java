//To store user's savings goals and savings progress
package com.spendwise.storage;

import java.io.File;
import java.io.FileWriter;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.BufferedReader;
import java.io.IOException;

public class FileManager {
    
    //Write data into a text file
    public static void saveData(String filename, String[] data, int count) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filename))){
            for (int i = 0; i<count; i++){
                writer.write(data[i]);
                writer.newLine();
            }
        }
    }
    
    //Load data from a texts file 
    public static int loadData(String filename, String[] data) throws IOException {
        File file = new File(filename);
        int count = 0;
        
        //First time using the application
        if (!file.exists()){
            return 0;
        }
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))){
            String line;
            while ((line = reader.readLine()) != null){
                if (count >= data.length){
                    throw new IOException("Storage array is full.");
                }
                
                data[count] = line;
                count++;
            }
        }
        return count;
    }
}
