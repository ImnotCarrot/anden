/**
 * Punctuality module: records the delay of every train at every stop it is seen at, from each
 * {@link dev.anden.live.LiveState}, into a table partitioned by service date (D-027); aggregates
 * them every night (D-028) and reads the aggregates back for the API (D-029).
 */
package dev.anden.punctuality;
