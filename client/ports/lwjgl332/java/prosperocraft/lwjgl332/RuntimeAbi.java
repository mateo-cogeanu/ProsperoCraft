/* SPDX-License-Identifier: GPL-3.0-or-later */
package prosperocraft.lwjgl332;

/** Validate the real JNI generation before copying any function table. */
final class RuntimeAbi {
 static void validate(String feature, int version, int slots) {
  boolean valid = "17".equals(feature) && version == 0x000a0000 && slots == 234;
  if (!valid) throw new LinkageError("LWJGL332 JNI generation mismatch");
 }
 private RuntimeAbi() { }
}
