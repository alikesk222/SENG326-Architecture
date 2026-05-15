///////////////////////////////////////////////////////////////////////////////////////////////
// checkstyle: Checks Java source code and other text files for adherence to a set of rules.
// Copyright (C) 2001-2026 the original author or authors.
//
// This library is free software; you can redistribute it and/or
// modify it under the terms of the GNU Lesser General Public
// License as published by the Free Software Foundation; either
// version 2.1 of the License, or (at your option) any later version.
//
// This library is distributed in the hope that it will be useful,
// but WITHOUT ANY WARRANTY; without even the implied warranty of
// MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
// Lesser General Public License for more details.
//
// You should have received a copy of the GNU Lesser General Public
// License along with this library; if not, write to the Free Software
// Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
///////////////////////////////////////////////////////////////////////////////////////////////

package com.puppycrawl.tools.checkstyle.api;

import java.io.File;
import java.util.Objects;

/**
 * Utility methods used by classes in the api package.
 */
final class ApiUtil {

    /** The extension separator. */
    private static final String EXTENSION_SEPARATOR = ".";

    /** For cases where no tokens should be accepted. */
    static final String[] EMPTY_STRING_ARRAY = new String[0];

    private ApiUtil() {
    }

    /**
     * Returns whether the file extension matches what we are meant to process.
     *
     * @param file           the file to be checked.
     * @param fileExtensions files extensions, empty property in config makes it
     *                       matches all.
     * @return whether there is a match.
     */
    static boolean matchesFileExtension(File file, String... fileExtensions) {
        boolean result = false;
        if (fileExtensions == null || fileExtensions.length == 0) {
            result = true;
        } else {
            final String[] withDotExtensions = new String[fileExtensions.length];
            for (int i = 0; i < fileExtensions.length; i++) {
                final String extension = fileExtensions[i];
                if (extension.startsWith(EXTENSION_SEPARATOR)) {
                    withDotExtensions[i] = extension;
                } else {
                    withDotExtensions[i] = EXTENSION_SEPARATOR + extension;
                }
            }

            final String fileName = file.getName();
            for (final String fileExtension : withDotExtensions) {
                if (fileName.endsWith(fileExtension)) {
                    result = true;
                    break;
                }
            }
        }

        return result;
    }

    /**
     * Returns the length of a String prefix with tabs expanded.
     *
     * @param inputString the input String
     * @param toIdx       index in string (exclusive) where the calculation stops
     * @param tabWidth    the distance between tab stop position.
     * @return the length of string.substring(0, toIdx) with tabs expanded.
     */
    static int lengthExpandedTabs(String inputString, int toIdx, int tabWidth) {
        int len = 0;
        for (int idx = 0; idx < toIdx; idx++) {
            if (inputString.codePointAt(idx) == '\t') {
                len = (len / tabWidth + 1) * tabWidth;
            } else {
                len++;
            }
        }
        return len;
    }

    /**
     * Checks if the value arg is blank by either being null, empty,
     * or containing only whitespace characters.
     *
     * @param value a string to check.
     * @return true if the arg is blank.
     */
    static boolean isBlank(String value) {
        return Objects.isNull(value)
                || indexOfNonWhitespace(value) >= value.length();
    }

    /**
     * Finds the index of the first non-whitespace character in a string.
     *
     * @param value the string to inspect.
     * @return the index of the first non-whitespace character.
     */
    private static int indexOfNonWhitespace(String value) {
        final int length = value.length();
        int left = 0;
        while (left < length) {
            final int codePointAt = value.codePointAt(left);
            if (!Character.isWhitespace(codePointAt)) {
                break;
            }
            left += Character.charCount(codePointAt);
        }
        return left;
    }
}