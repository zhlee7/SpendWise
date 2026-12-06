//
package com.spendwise.history;

/**
 * @author eeling
 */
public class PurchaseHistoryManager {
    
    private PurchaseRecord[] records = new PurchaseRecord[100];
    private int count = 0;
    
    //Add a new record
    public void addRecord(PurchaseRecord newRecord){
        
        if (newRecord == null){
            throw new IllegalArgumentException("Record cannot be null.");
        }
        
        if (count >= records.length){
            throw new IllegalStateException("Purchase history is full.");
        }
        
        records[count] = newRecord;
        count++;
    }
    
    //Retrieve specific record
    public PurchaseRecord getRecord(int index){
        
        if(index < 0 || index >= count){
            throw new IndexOutOfBoundsException("Invalid record index.");
        }
        
        return records[index];
    }
    
    //Retrieve all stored records
    public PurchaseRecord[] getRecords(){
        PurchaseRecord[] result = new PurchaseRecord[count];
        
        for (int i = 0; i<count; i++){
            result[i] = records[i];
        }
        
        return result;
    }
    
    //Retrive the number of records
    public int getCount(){
        return count;
    }
    
    //Delete a record
    public void deteleRecord (int index){
        
        if (index<0 || index>=count){
            throw new IndexOutOfBoundsException("Invalid reecord index.");
        }
        
        for (int i = index; i<count - 1; i++){
            records[i] = records[i+1];
        }
        
        records[count-1] = null;
        count--;
    }
}
