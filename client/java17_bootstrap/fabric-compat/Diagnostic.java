/* SPDX-License-Identifier: GPL-3.0-or-later */
package javax.tools;

// Only the log levels referenced from MessageRouter, not a compiler implementation.
public interface Diagnostic {
 enum Kind { ERROR, WARNING, MANDATORY_WARNING, NOTE, OTHER }
}
