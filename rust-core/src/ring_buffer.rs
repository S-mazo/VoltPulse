pub const DEFAULT_CAPACITY: usize = 180;

#[derive(Debug, Clone)]
pub struct RingBuffer {
    data: Vec<f32>,
    capacity: usize,
    write_pos: usize,
    len: usize,
}

impl Default for RingBuffer {
    fn default() -> Self {
        Self::new(DEFAULT_CAPACITY)
    }
}

impl RingBuffer {
    pub fn new(capacity: usize) -> Self {
        Self {
            data: vec![0.0; capacity],
            capacity,
            write_pos: 0,
            len: 0,
        }
    }

    pub fn push(&mut self, value: f32) {
        if self.capacity == 0 {
            return;
        }
        self.data[self.write_pos] = value;
        self.write_pos += 1;
        if self.write_pos == self.capacity {
            self.write_pos = 0;
        }
        if self.len < self.capacity {
            self.len += 1;
        }
    }

    /// Returns stored values ordered from oldest to newest.
    pub fn as_vec(&self) -> Vec<f32> {
        if self.len == 0 {
            return Vec::new();
        }
        if self.len < self.capacity {
            return self.data[..self.len].to_vec();
        }
        let mut out = Vec::with_capacity(self.len);
        out.extend_from_slice(&self.data[self.write_pos..]);
        out.extend_from_slice(&self.data[..self.write_pos]);
        out
    }

    pub fn min_max(&self) -> (f32, f32) {
        if self.len == 0 {
            return (0.0, 0.0);
        }
        let mut min = f32::INFINITY;
        let mut max = f32::NEG_INFINITY;
        let mut found = false;
        for &v in &self.data[..self.len] {
            if v.is_finite() {
                if v < min {
                    min = v;
                }
                if v > max {
                    max = v;
                }
                found = true;
            }
        }
        if found {
            (min, max)
        } else {
            (0.0, 0.0)
        }
    }

    #[allow(dead_code)]
    pub fn mean(&self) -> f32 {
        if self.len == 0 {
            return 0.0;
        }
        let mut sum = 0.0_f64;
        let mut count = 0_usize;
        for &v in &self.data[..self.len] {
            if v.is_finite() {
                sum += v as f64;
                count += 1;
            }
        }
        if count == 0 {
            0.0
        } else {
            (sum / count as f64) as f32
        }
    }

    #[allow(dead_code)]
    pub fn clear(&mut self) {
        self.write_pos = 0;
        self.len = 0;
    }

    #[allow(dead_code)]
    pub fn len(&self) -> usize {
        self.len
    }

    #[allow(dead_code)]
    pub fn is_empty(&self) -> bool {
        self.len == 0
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn empty_and_basic_stats() {
        let mut rb = RingBuffer::new(4);
        assert!(rb.is_empty());
        assert_eq!(rb.len(), 0);
        assert_eq!(rb.min_max(), (0.0, 0.0));
        assert_eq!(rb.mean(), 0.0);
        assert!(rb.as_vec().is_empty());

        rb.push(10.0);
        rb.push(-2.0);
        assert!(!rb.is_empty());
        assert_eq!(rb.len(), 2);
        assert_eq!(rb.as_vec(), vec![10.0, -2.0]);
        assert_eq!(rb.min_max(), (-2.0, 10.0));
        assert!((rb.mean() - 4.0).abs() < 1e-6);
    }

    #[test]
    fn wraparound_preserves_order_and_capacity() {
        let mut rb = RingBuffer::new(3);
        let ptr_before = rb.data.as_ptr();
        for v in [1.0, 2.0, 3.0, 4.0, 5.0] {
            rb.push(v);
        }
        assert_eq!(rb.data.as_ptr(), ptr_before);
        assert_eq!(rb.len(), 3);
        assert_eq!(rb.as_vec(), vec![3.0, 4.0, 5.0]);
        assert_eq!(rb.min_max(), (3.0, 5.0));
        assert!((rb.mean() - 4.0).abs() < 1e-6);

        rb.clear();
        assert!(rb.is_empty());
        assert_eq!(rb.len(), 0);
        assert_eq!(rb.min_max(), (0.0, 0.0));
        assert_eq!(rb.mean(), 0.0);
        assert!(rb.as_vec().is_empty());
        assert_eq!(rb.data.as_ptr(), ptr_before);
    }

    #[test]
    fn zero_capacity_is_safe() {
        let mut rb = RingBuffer::new(0);
        rb.push(42.0);
        assert!(rb.is_empty());
        assert_eq!(rb.as_vec(), Vec::<f32>::new());
        assert_eq!(rb.min_max(), (0.0, 0.0));
        assert_eq!(rb.mean(), 0.0);
    }
}
