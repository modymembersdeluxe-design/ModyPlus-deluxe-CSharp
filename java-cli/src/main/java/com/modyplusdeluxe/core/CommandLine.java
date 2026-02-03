package com.modyplusdeluxe.core;

import java.nio.file.Path;
import java.util.List;

public record CommandLine(Path executable, List<String> args) {
}
