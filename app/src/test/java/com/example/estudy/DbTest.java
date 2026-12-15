package com.example.estudy;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DbTest {

    @Test
    public void emailKeyRoundTrip() {
        assertEquals("Jane,Doe@gmail,com", Db.key("Jane.Doe@gmail.com"));
        assertEquals("jane.doe@gmail.com", Db.email("jane,doe@gmail,com"));
        assertEquals("jane.doe@gmail.com", Db.email(Db.key(" jane.doe@gmail.com ")));
    }

    @Test
    public void keyIsIdempotent() {
        assertEquals(Db.key("a.b@c.com"), Db.key(Db.key("a.b@c.com")));
    }

    @Test
    public void safeKeyRemovesForbiddenCharacters() {
        assertEquals("Dr_ A_ Rahman", Db.safeKey("Dr. A/ Rahman"));
        assertEquals("_", Db.safeKey("  "));
        assertEquals("_", Db.safeKey(null));
    }
}
