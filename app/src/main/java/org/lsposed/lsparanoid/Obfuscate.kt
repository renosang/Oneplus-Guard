package org.lsposed.lsparanoid

/**
 * Source-retention no-op shim for LuckyTool-Reborn's @Obfuscate annotations
 * so all 61 hookers and 342 scope hooks compile cleanly without lsparanoid bytecode rewriting.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
annotation class Obfuscate
