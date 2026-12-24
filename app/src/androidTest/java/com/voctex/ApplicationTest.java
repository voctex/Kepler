package com.voctex;

import static org.junit.Assert.assertEquals;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ApplicationTest {
    @Test
    public void applicationPackageIsKepler() {
        assertEquals("com.voctex", ApplicationProvider.getApplicationContext().getPackageName());
    }
}
