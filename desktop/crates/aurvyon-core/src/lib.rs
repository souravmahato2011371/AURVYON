//! Platform-neutral identity and target information for AURVYON Desktop OS.
//!
//! This crate deliberately avoids probing privileged system interfaces. Runtime
//! hardware and session discovery will live in dedicated, testable adapters.

/// Product name presented by AURVYON's native desktop track.
pub const PRODUCT_NAME: &str = "AURVYON Desktop OS";

/// Current development-stage label. This is not a release-readiness claim.
pub const RELEASE_CHANNEL: &str = "development";

/// Describes the supported architecture family of the current process.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Architecture {
    X86_64,
    Aarch64,
    Other,
}

impl Architecture {
    /// Detects the architecture for which this binary was compiled.
    pub const fn current() -> Self {
        match std::env::consts::ARCH {
            "x86_64" => Self::X86_64,
            "aarch64" => Self::Aarch64,
            _ => Self::Other,
        }
    }

    /// Returns the canonical Rust target architecture name.
    pub const fn as_str(self) -> &'static str {
        match self {
            Self::X86_64 => "x86_64",
            Self::Aarch64 => "aarch64",
            Self::Other => "other",
        }
    }
}

/// A read-only description of this AURVYON build.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct BuildIdentity {
    pub product: &'static str,
    pub version: &'static str,
    pub channel: &'static str,
    pub architecture: Architecture,
}

impl BuildIdentity {
    /// Returns identity metadata embedded in the running binary.
    pub const fn current() -> Self {
        Self {
            product: PRODUCT_NAME,
            version: env!("CARGO_PKG_VERSION"),
            channel: RELEASE_CHANNEL,
            architecture: Architecture::current(),
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn build_identity_has_expected_product_name() {
        assert_eq!(BuildIdentity::current().product, "AURVYON Desktop OS");
    }

    #[test]
    fn architecture_name_is_non_empty() {
        assert!(!Architecture::current().as_str().is_empty());
    }

    #[test]
    fn build_channel_is_development() {
        assert_eq!(BuildIdentity::current().channel, "development");
    }
}
