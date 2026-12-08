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
package org.xwiki.contrib.notes.test.po;

import java.util.List;

import org.openqa.selenium.By;
import org.xwiki.index.tree.test.po.DocumentTreeElement;
import org.xwiki.test.ui.po.ViewPage;
import org.xwiki.tree.test.po.TreeNodeElement;

/**
 * The home page of the Notes Application, listing the notes in a document tree.
 *
 * @version $Id$
 * @since 1.3
 */
public class NotesHomePage extends ViewPage
{
    /**
     * Opens the Notes home page.
     *
     * @return the Notes home page
     */
    public static NotesHomePage gotoPage()
    {
        getUtil().gotoPage("Notes", "WebHome");
        return new NotesHomePage();
    }

    /**
     * @return the titles of the notes listed at the top level of the tree
     */
    public List<String> getNoteTitles()
    {
        return getTitles(getNotesTree().getTopLevelNodes());
    }

    /**
     * Expands the tree along the given path of notes and returns the titles of the children of the last one.
     *
     * @param titlePath the titles of the notes to expand, from the top level down
     * @return the titles of the children of the last note of the path
     */
    public List<String> getChildNoteTitles(String... titlePath)
    {
        List<TreeNodeElement> nodes = getNotesTree().getTopLevelNodes();
        for (String title : titlePath) {
            TreeNodeElement node = nodes.stream().filter(candidate -> title.equals(candidate.getLabel())).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No note titled [" + title + "] in the tree"));
            nodes = node.open().waitForIt().getChildren();
        }
        return getTitles(nodes);
    }

    private DocumentTreeElement getNotesTree()
    {
        return new DocumentTreeElement(getDriver().findElement(By.cssSelector("#xwikicontent .xtree"))).waitForIt();
    }

    private List<String> getTitles(List<TreeNodeElement> nodes)
    {
        return nodes.stream().map(TreeNodeElement::getLabel).toList();
    }
}
