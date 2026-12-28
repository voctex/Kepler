//package com.voctex.feature.examples.lifecycle.database;
//
//import androidx.lifecycle.LiveData;
//import androidx.room.Dao;
//import androidx.room.Insert;
//import androidx.room.OnConflictStrategy;
//import androidx.room.Query;
//
//import com.voctex.feature.examples.lifecycle.bean.UserBean;
//
//
///**
// * @author Voctex
// * on 2018/08/17 10:39
// */
//@Dao
//public interface UserDao {
//
//    @Insert(onConflict = OnConflictStrategy.REPLACE)
//    void save(UserBean userBean);
//
//    @Query("Select * from UserBean where id=:userId")
//    LiveData<UserBean> load(String userId);
//
//}
