/*
 * See the NOTICE file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package org.xwiki.contrib.notes.test.ui;

import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.xwiki.contrib.notes.test.po.NotesHomePage;
import org.xwiki.extension.ExtensionId;
import org.xwiki.extension.test.po.ExtensionAdministrationPage;
import org.xwiki.extension.test.po.ExtensionPane;
import org.xwiki.extension.test.po.LogItemPane;
import org.xwiki.extension.test.po.UnusedPagesPane;
import org.xwiki.logging.LogLevel;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.panels.test.po.ApplicationsPanel;
import org.xwiki.test.docker.junit5.UITest;
import org.xwiki.test.ui.TestUtils;
import org.xwiki.test.ui.po.ViewPage;
import org.xwiki.test.ui.po.editor.WikiEditPage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Functional tests for the Notes Application: its installation, the creation of notes, nested ones included, its
 * downgrade and its uninstallation.
 *
 * @version $Id$
 */
@UITest(
    extraJARs = {
        // The extension index script service, used by the Extensions administration and the Dashboard editor, is a
        // core extension, so the extension index implementation it expects has to be a core extension too.
        "org.xwiki.platform:xwiki-platform-extension-index"
    },
    // Take the version of the extra JARs from the dependencies of the module, since it's not the version of the module.
    resolveExtraJARs = true
)
class NotesIT
{
    private static final String NOTES = "Notes";

    private static final String WEB_HOME = "WebHome";

    private static final String NOTES_EXTENSION_ID = "org.xwiki.contrib:application-notes";

    private static final String OLD_VERSION = "1.0.1";

    private static final String DASHBOARD_TEMPLATE = "Dashboard.SpaceDashboardTemplateProvider";

    @BeforeAll
    static void beforeAll(TestUtils setup)
    {
        setup.loginAsSuperAdmin();
    }

    @Test
    @Order(1)
    void install()
    {
        ApplicationsPanel applicationsPanel = ApplicationsPanel.gotoPage();
        assertTrue(applicationsPanel.containsApplication(NOTES));

        ViewPage notesHome = applicationsPanel.clickApplication(NOTES);
        assertEquals(NOTES, notesHome.getDocumentTitle());
        assertFalse(notesHome.hasRenderingError());
    }

    @Test
    @Order(2)
    void createNote()
    {
        ApplicationsPanel.gotoPage().clickApplication(NOTES).createPage().createPage("My note", null, null, false);
        WikiEditPage editPage = new WikiEditPage();
        editPage.setContent("The content of my note.");
        ViewPage note = editPage.clickSaveAndView();
        assertEquals("My note", note.getDocumentTitle());
        assertEquals("The content of my note.", note.getContent());

        assertTrue(NotesHomePage.gotoPage().getNoteTitles().contains("My note"));
    }

    @Test
    @Order(3)
    void createNestedNotesAsAdmin(TestUtils setup)
    {
        createAndCheckNestedNotes(setup, "");
    }

    @Test
    @Order(4)
    void createNestedNotesAsSimpleUser(TestUtils setup)
    {
        // The terminal page option of the Create form is displayed only to advanced users.
        setup.createUserAndLogin("NotesUser", "pass", "usertype", "Advanced");

        createAndCheckNestedNotes(setup, "User");
    }

    @Test
    @Order(5)
    void downgrade(TestUtils setup) throws Exception
    {
        setup.loginAsSuperAdmin();

        ExtensionPane extensionPane = ExtensionAdministrationPage.gotoPage().getSearchBar().clickAdvancedSearch()
            .search(NOTES_EXTENSION_ID, OLD_VERSION).getExtension(0);
        // Resolving the old version from the remote repository can be slow.
        extensionPane = extensionPane.downgrade().confirm(60);
        // The old version doesn't ship the NotesCode pages anymore, so their deletion is proposed.
        UnusedPagesPane unusedPages = extensionPane.openProgressSection().getUnusedPages();
        assertTrue(unusedPages.contains("NotesCode", WEB_HOME));
        assertTrue(unusedPages.contains("NotesCode", "Translations"));
        extensionPane = extensionPane.confirm();

        assertEquals("installed", extensionPane.getStatus());
        assertEquals(OLD_VERSION, extensionPane.getVersion());
        assertEquals(List.of(), getMessages(
            extensionPane.openProgressSection().getJobLog(LogLevel.ERROR, LogLevel.WARN)));
        assertFalse(setup.pageExists("NotesCode", WEB_HOME));
        assertFalse(setup.pageExists("NotesCode", "Translations"));
    }

    @Test
    @Order(6)
    void uninstall(TestUtils setup) throws Exception
    {
        ExtensionPane extensionPane = ExtensionAdministrationPage.gotoInstalledExtensions().getSearchBar()
            .clickAdvancedSearch().search(new ExtensionId(NOTES_EXTENSION_ID, OLD_VERSION)).getExtension(0);
        // The first confirmation starts the uninstall, the second one deletes the pages of the extension.
        extensionPane = extensionPane.uninstall().confirm().confirm();

        assertEquals(List.of(), getMessages(
            extensionPane.openProgressSection().getJobLog(LogLevel.ERROR, LogLevel.WARN)));
        assertFalse(ApplicationsPanel.gotoPage().containsApplication(NOTES));
        // The NotesCode pages are already gone since the downgrade, and the 1.0.1 version keeps its code in Notes.
        assertFalse(setup.pageExists(NOTES, WEB_HOME));
        assertFalse(setup.pageExists(NOTES, "Translations"));
    }

    /**
     * Creates, from the Notes home page, a non-terminal Dashboard note holding a non-terminal note holding a terminal
     * note, and a terminal note next to which a sibling is created, then checks the tree of the notes.
     *
     * @param setup the test setup
     * @param prefix the prefix of the titles of the created notes, to keep them distinct between the users
     */
    private void createAndCheckNestedNotes(TestUtils setup, String prefix)
    {
        String test1 = prefix + "TEST1";
        String test2 = prefix + "TEST2";
        String test3 = prefix + "TEST3";
        String qa1 = prefix + "QA1";
        String qa2 = prefix + "QA2";

        NotesHomePage.gotoPage().createPage().createPageFromTemplate(test1, null, null, DASHBOARD_TEMPLATE, false);
        // The Dashboard type opens the new note in edit mode.
        ViewPage test1Page = setup.gotoPage(new DocumentReference("xwiki", List.of(NOTES, test1), WEB_HOME));
        ViewPage test2Page = createNote(test1Page, test2, false);
        createNote(test2Page, test3, true);

        ViewPage qa1Page = createNote(NotesHomePage.gotoPage(), qa1, true);
        // Creating from a terminal note proposes its parent as the location, so the new note is a sibling.
        createNote(qa1Page, qa2, true);

        NotesHomePage notesHome = NotesHomePage.gotoPage();
        assertTrue(notesHome.getNoteTitles().containsAll(List.of(test1, qa1, qa2)));
        assertEquals(List.of(test2), notesHome.getChildNoteTitles(test1));
        assertEquals(List.of(test3), notesHome.getChildNoteTitles(test1, test2));
    }

    private ViewPage createNote(ViewPage from, String title, boolean terminal)
    {
        from.createPage().createPage(title, null, null, terminal);
        WikiEditPage editPage = new WikiEditPage();
        editPage.setContent(title + " content");
        return editPage.clickSaveAndView();
    }

    private List<String> getMessages(List<LogItemPane> logItems)
    {
        return logItems.stream().map(LogItemPane::getMessage).toList();
    }
}
