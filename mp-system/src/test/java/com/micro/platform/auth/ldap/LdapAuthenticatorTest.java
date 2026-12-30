package com.micro.platform.auth.ldap;

import com.unboundid.ldap.listener.InMemoryDirectoryServer;
import com.unboundid.ldap.listener.InMemoryDirectoryServerConfig;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LdapAuthenticatorTest {

    private static InMemoryDirectoryServer server;
    private static int port;

    @BeforeAll
    static void startLdap() throws Exception {
        InMemoryDirectoryServerConfig config = new InMemoryDirectoryServerConfig("dc=example,dc=com");
        config.addAdditionalBindCredentials("cn=admin,dc=example,dc=com", "admin");
        server = new InMemoryDirectoryServer(config);
        server.startListening();
        port = server.getListenPort();
        server.add("dn: dc=example,dc=com",
                "objectClass: top", "objectClass: domain", "dc: example");
        server.add("dn: ou=people,dc=example,dc=com",
                "objectClass: top", "objectClass: organizationalUnit", "ou: people");
        server.add("dn: uid=alice,ou=people,dc=example,dc=com",
                "objectClass: top", "objectClass: person", "objectClass: organizationalPerson",
                "objectClass: inetOrgPerson", "uid: alice", "cn: Alice", "sn: A",
                "mail: alice@example.com", "userPassword: secret",
                "businessCategory: cn=tech,ou=groups,dc=example,dc=com");
    }

    @AfterAll
    static void stopLdap() {
        if (server != null) {
            server.shutDown(true);
        }
    }

    @Test
    void searchModeAuthenticatesAndReadsAttributes() {
        LdapAuthenticator authenticator = new LdapAuthenticator(properties(false));

        LdapAuthResult result = authenticator.authenticate("alice", "secret");

        assertEquals("alice", result.username());
        assertEquals("Alice", result.displayName());
        assertEquals("alice@example.com", result.email());
        assertEquals(1, result.groups().size());
        assertEquals("cn=tech,ou=groups,dc=example,dc=com", result.groups().get(0));
    }

    @Test
    void wrongPasswordIsInvalidCredentials() {
        LdapAuthenticator authenticator = new LdapAuthenticator(properties(false));

        LdapAuthenticationException error = assertThrows(LdapAuthenticationException.class,
                () -> authenticator.authenticate("alice", "wrong"));

        assertEquals(LdapAuthenticationException.Reason.INVALID_CREDENTIALS, error.getReason());
    }

    @Test
    void emptyPasswordIsRejectedBeforeBind() {
        LdapAuthenticator authenticator = new LdapAuthenticator(properties(false));

        LdapAuthenticationException error = assertThrows(LdapAuthenticationException.class,
                () -> authenticator.authenticate("alice", ""));

        assertEquals(LdapAuthenticationException.Reason.INVALID_CREDENTIALS, error.getReason());
    }

    @Test
    void filterInjectionCannotMatchAnotherUser() {
        LdapAuthenticator authenticator = new LdapAuthenticator(properties(false));

        LdapAuthenticationException error = assertThrows(LdapAuthenticationException.class,
                () -> authenticator.authenticate("*)(uid=*", "secret"));

        assertEquals(LdapAuthenticationException.Reason.INVALID_CREDENTIALS, error.getReason());
    }

    @Test
    void directBindPatternWorks() {
        LdapAuthProperties properties = properties(false);
        properties.setUserDnPattern("uid={0},ou=people,dc=example,dc=com");

        LdapAuthResult result = new LdapAuthenticator(properties).authenticate("alice", "secret");

        assertEquals("alice", result.username());
    }

    @Test
    void unavailableServerIsReportedAsUnavailable() {
        LdapAuthProperties properties = properties(false);
        properties.setUrl("ldap://127.0.0.1:1");

        LdapAuthenticationException error = assertThrows(LdapAuthenticationException.class,
                () -> new LdapAuthenticator(properties).authenticate("alice", "secret"));

        assertEquals(LdapAuthenticationException.Reason.UNAVAILABLE, error.getReason());
    }

    @Test
    void escapesFilterAndDnValues() {
        assertEquals("\\28uid=\\2a\\29", LdapAuthenticator.escapeFilter("(uid=*)"));
        assertEquals("a\\,b\\=c", LdapAuthenticator.escapeDn("a,b=c"));
    }

    private LdapAuthProperties properties(boolean direct) {
        LdapAuthProperties properties = new LdapAuthProperties();
        properties.setEnabled(true);
        properties.setUrl("ldap://127.0.0.1:" + port);
        properties.setBaseDn("ou=people,dc=example,dc=com");
        properties.setUserSearchFilter("(uid={0})");
        properties.setBindDn("cn=admin,dc=example,dc=com");
        properties.setBindPassword("admin");
        properties.setDisplayNameAttribute("cn");
        properties.setEmailAttribute("mail");
        properties.setMemberOfAttribute("businessCategory");
        properties.setConnectTimeoutMs(2000);
        properties.setReadTimeoutMs(2000);
        if (direct) {
            properties.setUserDnPattern("uid={0},ou=people,dc=example,dc=com");
        }
        return properties;
    }
}
