package com.example.estudy;

/** A row in a people list (search results, mentors, inbox). */
public class Person {
    public final String name;
    public final String email;
    /** Optional second line, such as a matched skill or the last chat message. */
    public final String subtitle;
    public final long time;

    public Person(String name, String email, String subtitle, long time) {
        this.name = name;
        this.email = email;
        this.subtitle = subtitle;
        this.time = time;
    }

    public Person(String name, String email, String subtitle) {
        this(name, email, subtitle, 0);
    }
}
