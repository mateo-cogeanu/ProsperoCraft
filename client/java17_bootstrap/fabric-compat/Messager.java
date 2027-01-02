/* SPDX-License-Identifier: GPL-3.0-or-later */
package javax.annotation.processing;

// Mixin's runtime logger implements the two-argument method even without javac.
public interface Messager {
 void printMessage(javax.tools.Diagnostic.Kind kind, CharSequence text);
}
