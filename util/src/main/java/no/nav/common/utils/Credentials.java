package no.nav.common.utils;

@SuppressWarnings("ClassCanBeRecord")
public class Credentials {
    public final String username;
    public final String password;

    public Credentials(String username, String password) {
        this.username = username;
        this.password = password;
    }
}
