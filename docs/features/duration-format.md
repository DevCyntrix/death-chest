---
description: The format of the remaining time
---

# Duration format

The duration format changes how the placeholders `${duration}` and `${thief_duration}` look like.

```yaml
duration-format: 'mm:ss'
```

| Character | Element |
| --------- | ------- |
| `y` | Years |
| `M` | Months |
| `d` | Days |
| `H` | Hours |
| `m` | Minutes |
| `s` | Seconds |
| `S` | Milliseconds |
| `'text'` | Any text |

## Examples

These examples show 1 hour, 5 minutes and 9 seconds:

| Format | Result |
| ------ | ------ |
| `mm:ss` | `65:09` |
| `HH:mm:ss` | `01:05:09` |
| `H'h' m'm' s's'` | `1h 5m 9s` |

If the format contains single quotes, put it into double quotes:

```yaml
duration-format: "H'h' m'm' s's'"
```

The plugin uses the [DurationFormatUtils of Apache Commons Lang](https://commons.apache.org/proper/commons-lang/apidocs/org/apache/commons/lang3/time/DurationFormatUtils.html).
